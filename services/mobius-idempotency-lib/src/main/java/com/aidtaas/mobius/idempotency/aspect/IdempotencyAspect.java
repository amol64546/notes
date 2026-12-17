/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.aspect;

import com.aidtaas.mobius.error.services.exception.ApiException;
import com.aidtaas.mobius.idempotency.annotation.Idempotency;
import com.aidtaas.mobius.idempotency.constant.IdempotencyConstant;
import com.aidtaas.mobius.idempotency.error.IdempotencyError;
import com.aidtaas.mobius.idempotency.error.ProceedFailure;
import com.aidtaas.mobius.idempotency.records.IdempotencyRecord;
import com.aidtaas.mobius.idempotency.records.Result;
import com.aidtaas.mobius.idempotency.repository.IdempotencyStore;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;

/** Aspect for handling idempotency. */
@Aspect
@Slf4j
@RequiredArgsConstructor
public class IdempotencyAspect {

  private final IdempotencyStore idempotencyStore;
  private final ObjectMapper objectMapper;
  private final HttpServletRequest httpServletRequest;

  /**
   * Advice to check idempotency based on standard idempotency annotation.
   *
   * @param joinPoint ProceedingJoinPoint
   * @param idempotency Idempotency
   * @return Object
   * @throws Throwable if proceeding fails
   */
  @Around("@annotation(idempotency)")
  public Object checkIdempotency(ProceedingJoinPoint joinPoint, Idempotency idempotency)
      throws Throwable {
    return handleIdempotency(joinPoint, true);
  }

  /**
   * Advice to check idempotency based on global idempotency annotation.
   *
   * @param joinPoint ProceedingJoinPoint
   * @return Object
   * @throws Throwable if proceeding fails
   */
  @Around("@annotation(com.aidtaas.mobius.idempotency.annotation.GlobalIdempotency)")
  public Object checkGlobalIdempotency(ProceedingJoinPoint joinPoint) throws Throwable {
    return handleIdempotency(joinPoint, false);
  }

  /**
   * Handles idempotency execution.
   *
   * @param joinPoint ProceedingJoinPoint
   * @param requireTenant boolean
   * @return Object
   * @throws Throwable if proceeding fails
   */
  private Object handleIdempotency(ProceedingJoinPoint joinPoint, boolean requireTenant)
      throws Throwable {

    String idempotencyKey =
        header(
            IdempotencyConstant.IDEMPOTENCY_HEADER,
            IdempotencyConstant.IDEMPOTENCY_HEADER_ALIAS,
            IdempotencyConstant.IDEMPOTENCY_HEADER_LEGACY);

    if (!StringUtils.hasText(idempotencyKey)) {
      throw new ApiException(
          IdempotencyError.MISSING_IDEMPOTENCY_KEY,
          "Missing required header: " + IdempotencyConstant.IDEMPOTENCY_HEADER);
    }

    String tenantId = "";
    if (requireTenant) {
      tenantId = header(IdempotencyConstant.TENANT_HEADER, IdempotencyConstant.TENANT_HEADER_ALIAS);

      if (!StringUtils.hasText(tenantId)) {
        tenantId = header(IdempotencyConstant.TENANT_USER_HEADER);
      }

      if (!StringUtils.hasText(tenantId)) {
        throw new ApiException(
            IdempotencyError.MISSING_TENANT_ID,
            "Missing required header: "
                + IdempotencyConstant.TENANT_HEADER
                + " or "
                + IdempotencyConstant.TENANT_USER_HEADER);
      }
    }

    String fingerprint = fingerprint(joinPoint, tenantId);
    AtomicReference<Object> liveResponse = new AtomicReference<>();

    Result result;
    try {
      result =
          idempotencyStore.execute(
              tenantId,
              idempotencyKey,
              fingerprint,
              () -> {
                try {
                  Object response = joinPoint.proceed();
                  liveResponse.set(response);

                  String responseBody;
                  int responseStatus = HttpStatus.OK.value();

                  if (response instanceof ResponseEntity<?> responseEntity) {
                    responseBody = objectMapper.writeValueAsString(responseEntity.getBody());
                    responseStatus = responseEntity.getStatusCode().value();
                  } else {
                    responseBody = objectMapper.writeValueAsString(response);
                  }

                  if (!HttpStatus.valueOf(responseStatus).is2xxSuccessful()) {
                    log.info(
                        "Skipping idempotency record save for key: {} because response status"
                            + " is {}",
                        idempotencyKey,
                        responseStatus);
                    return null;
                  }

                  return IdempotencyRecord.builder()
                      .idempotencyKey(idempotencyKey)
                      .fingerprint(fingerprint)
                      .responseBody(responseBody)
                      .responseStatus(responseStatus)
                      .processedAt(new Date())
                      .build();
                } catch (Throwable t) {
                  throw new ProceedFailure(t);
                }
              });
    } catch (ProceedFailure e) {
      throw e.getCause();
    }

    IdempotencyRecord record = result.record();

    if (record == null) {
      return liveResponse.get();
    }

    if (result.replayed()) {
      log.info("Idempotency replay for key: {}", idempotencyKey);
      Object body = objectMapper.readValue(record.getResponseBody(), Object.class);
      return ResponseEntity.status(record.getResponseStatus())
          .header(IdempotencyConstant.REPLAYED_HEADER, Boolean.toString(true))
          .header(IdempotencyConstant.IDEMPOTENCY_HEADER, idempotencyKey)
          .header(IdempotencyConstant.PROCESSED_AT_HEADER, formatDate(new Date()))
          .body(body);
    }

    log.info("Idempotency record saved for key: {}", idempotencyKey);
    Object response = liveResponse.get();
    if (response instanceof ResponseEntity<?> responseEntity) {
      return ResponseEntity.status(responseEntity.getStatusCode())
          .headers(responseEntity.getHeaders())
          .header(IdempotencyConstant.REPLAYED_HEADER, Boolean.toString(false))
          .header(IdempotencyConstant.IDEMPOTENCY_HEADER, idempotencyKey)
          .header(IdempotencyConstant.PROCESSED_AT_HEADER, formatDate(record.getProcessedAt()))
          .body(responseEntity.getBody());
    }
    return response;
  }

  private String formatDate(Date date) {
    return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'").format(date);
  }

  /**
   * Derives a stable request fingerprint as {@code SHA-256(method + canonical path + normalized
   * body + tenant)}, so a replayed idempotency key carrying a different request is detected as a
   * conflict. The HTTP method and canonical path are taken from the inbound request and the tenant
   * from the {@code tenantId} header; the body is the JSON request payload found among the
   * intercepted arguments, normalized so that semantically-equal payloads hash identically. The
   * idempotency key and any correlation id are deliberately excluded from the fingerprint.
   */
  private String header(String primary, String... aliases) {
    String value = httpServletRequest.getHeader(primary);
    if (StringUtils.hasText(value)) {
      return value;
    }
    for (String alias : aliases) {
      value = httpServletRequest.getHeader(alias);
      if (StringUtils.hasText(value)) {
        return value;
      }
    }
    return value;
  }

  private String fingerprint(ProceedingJoinPoint joinPoint, String tenantId) {
    try {
      String method = httpServletRequest.getMethod();
      String canonicalPath = httpServletRequest.getRequestURI();
      String canonical =
          String.join(
              "\n",
              method == null ? "" : method.toUpperCase(Locale.ROOT),
              canonicalPath == null ? "" : canonicalPath,
              normalizedBody(joinPoint),
              tenantId == null ? "" : tenantId);
      byte[] digest =
          MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (Exception e) {
      log.warn("Failed to compute request fingerprint: {}", e.getMessage());
      return "";
    }
  }

  /**
   * Extracts the JSON request payload from the intercepted arguments and returns it in normalized
   * form (object member keys sorted recursively; array order preserved). Servlet request/response
   * arguments and scalar arguments (method, path, tenant, keys, ids) are ignored. Returns an empty
   * string when the request carries no JSON body.
   */
  private String normalizedBody(ProceedingJoinPoint joinPoint) {
    for (Object arg : joinPoint.getArgs()) {
      JsonNode node = bodyNode(arg);
      if (node != null && node.isContainerNode()) {
        return canonicalize(node).toString();
      }
    }
    return "";
  }

  /**
   * Interprets an argument as a JSON node when it could be the request body: a {@link CharSequence}
   * is parsed as JSON (a raw JSON body becomes a container node; a plain id/string fails to parse
   * and is skipped), any non-servlet object is converted via the object mapper. Returns {@code
   * null} when the value is a servlet artifact or cannot be read as JSON.
   */
  private JsonNode bodyNode(Object arg) {
    if (arg == null || arg instanceof ServletRequest || arg instanceof ServletResponse) {
      return null;
    }
    try {
      if (arg instanceof CharSequence charSequence) {
        return objectMapper.readTree(charSequence.toString());
      }
      return objectMapper.valueToTree(arg);
    } catch (Exception e) {
      return null;
    }
  }

  /**
   * Recursively rewrites a JSON node so object member keys are in sorted order, yielding a
   * canonical serialization independent of the original key ordering. Array element order is
   * preserved because it is semantically significant.
   */
  private JsonNode canonicalize(JsonNode node) {
    if (node.isObject()) {
      ObjectNode sorted = objectMapper.createObjectNode();
      List<String> names = new ArrayList<>();
      node.fieldNames().forEachRemaining(names::add);
      Collections.sort(names);
      for (String name : names) {
        sorted.set(name, canonicalize(node.get(name)));
      }
      return sorted;
    }
    if (node.isArray()) {
      ArrayNode array = objectMapper.createArrayNode();
      node.forEach(element -> array.add(canonicalize(element)));
      return array;
    }
    return node;
  }
}

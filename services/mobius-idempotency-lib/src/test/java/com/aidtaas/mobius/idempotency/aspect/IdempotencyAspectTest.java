/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.aspect;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aidtaas.mobius.error.services.exception.ApiException;
import com.aidtaas.mobius.idempotency.annotation.Idempotency;
import com.aidtaas.mobius.idempotency.constant.IdempotencyConstant;
import com.aidtaas.mobius.idempotency.records.IdempotencyRecord;
import com.aidtaas.mobius.idempotency.records.Result;
import com.aidtaas.mobius.idempotency.repository.IdempotencyStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.aspectj.lang.ProceedingJoinPoint;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

/**
 * Behavioural tests for {@link IdempotencyAspect}. Covers header validation, fresh execution for
 * plain and {@link ResponseEntity} responses, the non-2xx "do not cache" path, replay rendering,
 * propagation of failures thrown by the advised method, and request-fingerprinting over the
 * intercepted arguments. The {@link IdempotencyStore} is mocked; its action supplier is invoked on
 * the fresh-execution path and bypassed on replay.
 */
@ExtendWith(MockitoExtension.class)
class IdempotencyAspectTest {

  @Mock private IdempotencyStore idempotencyStore;

  @Mock private HttpServletRequest httpServletRequest;

  @Mock private ProceedingJoinPoint joinPoint;

  private final ObjectMapper objectMapper = new ObjectMapper();
  private final Idempotency idempotency =
      new Idempotency() {
        @Override
        public Class<? extends java.lang.annotation.Annotation> annotationType() {
          return Idempotency.class;
        }
      };

  private IdempotencyAspect aspect;

  @BeforeEach
  void setUp() {
    aspect = new IdempotencyAspect(idempotencyStore, objectMapper, httpServletRequest);
  }

  /** Mock the store so the supplied action runs and its record is returned, non-replayed. */
  private void runActionOnExecute() {
    when(idempotencyStore.execute(anyString(), anyString(), anyString(), any()))
        .thenAnswer(
            invocation -> {
              Supplier<IdempotencyRecord> action = invocation.getArgument(3);
              return new Result(action.get(), false);
            });
  }

  private void stubHeaders(String key, String tenant) {
    when(httpServletRequest.getHeader(IdempotencyConstant.IDEMPOTENCY_HEADER)).thenReturn(key);
    if (key != null) {
      when(httpServletRequest.getHeader(IdempotencyConstant.TENANT_HEADER)).thenReturn(tenant);
      lenient()
          .when(httpServletRequest.getHeader(IdempotencyConstant.TENANT_HEADER_ALIAS))
          .thenReturn(null);
    }
  }

  @Test
  void missingIdempotencyKeyThrows() throws Throwable {
    when(httpServletRequest.getHeader(IdempotencyConstant.IDEMPOTENCY_HEADER)).thenReturn(" ");

    assertThatThrownBy(() -> aspect.checkIdempotency(joinPoint, idempotency))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining(IdempotencyConstant.IDEMPOTENCY_HEADER);

    verify(joinPoint, never()).proceed();
  }

  @Test
  void missingTenantThrows() throws Throwable {
    stubHeaders("key-1", null);

    assertThatThrownBy(() -> aspect.checkIdempotency(joinPoint, idempotency))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining(IdempotencyConstant.TENANT_HEADER);

    verify(joinPoint, never()).proceed();
  }

  /**
   * A tenant-user caller has no top-level tenantId (the identity-resolution filter upstream
   * deliberately leaves it blank for them) - only tenantUserId is populated. This must not be
   * treated as "missing tenant", it must fall back to scoping by tenantUserId instead.
   */
  @Test
  void missingTenantFallsBackToTenantUserHeader() throws Throwable {
    stubHeaders("key-1", null);
    when(httpServletRequest.getHeader(IdempotencyConstant.TENANT_USER_HEADER))
        .thenReturn("tenant-user-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {});
    when(joinPoint.proceed()).thenReturn(ResponseEntity.ok("done"));
    runActionOnExecute();

    Object result = aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(result).isInstanceOf(ResponseEntity.class);
    verify(joinPoint).proceed();
    verify(idempotencyStore).execute(eq("tenant-user-1"), anyString(), anyString(), any());
  }

  @Test
  void missingTenantAndTenantUserThrows() throws Throwable {
    stubHeaders("key-1", null);
    when(httpServletRequest.getHeader(IdempotencyConstant.TENANT_USER_HEADER)).thenReturn(" ");

    assertThatThrownBy(() -> aspect.checkIdempotency(joinPoint, idempotency))
        .isInstanceOf(ApiException.class)
        .hasMessageContaining(IdempotencyConstant.TENANT_HEADER)
        .hasMessageContaining(IdempotencyConstant.TENANT_USER_HEADER);

    verify(joinPoint, never()).proceed();
  }

  @Test
  void freshExecutionWithPlainResponseReturnsLiveResponse() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {"plain-id"});
    when(joinPoint.proceed()).thenReturn("hello");
    runActionOnExecute();

    Object result = aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(result).isEqualTo("hello");
    verify(joinPoint).proceed();
  }

  @Test
  void freshExecutionWithResponseEntityAddsNonReplayedHeaders() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    Map<String, Object> body = new LinkedHashMap<>();
    body.put("name", "widget");
    body.put("qty", 3);
    when(joinPoint.getArgs()).thenReturn(new Object[] {body});
    ResponseEntity<Map<String, Object>> entity =
        ResponseEntity.status(HttpStatus.CREATED).body(body);
    when(joinPoint.proceed()).thenReturn(entity);
    runActionOnExecute();

    Object result = aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(result).isInstanceOf(ResponseEntity.class);
    ResponseEntity<?> response = (ResponseEntity<?>) result;
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.REPLAYED_HEADER))
        .isEqualTo("false");
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.IDEMPOTENCY_HEADER))
        .isEqualTo("key-1");
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.PROCESSED_AT_HEADER))
        .isNotBlank();
    assertThat(response.getBody()).isEqualTo(body);
  }

  @Test
  void freshExecutionWithNon2xxResponseIsNotCachedAndReturnsLiveResponse() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {});
    ResponseEntity<String> entity = ResponseEntity.status(HttpStatus.BAD_REQUEST).body("nope");
    when(joinPoint.proceed()).thenReturn(entity);

    final AtomicReference<IdempotencyRecord> stored = new AtomicReference<>();
    when(idempotencyStore.execute(anyString(), anyString(), anyString(), any()))
        .thenAnswer(
            invocation -> {
              Supplier<IdempotencyRecord> action = invocation.getArgument(3);
              IdempotencyRecord produced = action.get();
              stored.set(produced);
              return new Result(produced, false);
            });

    Object result = aspect.checkIdempotency(joinPoint, idempotency);

    // Non-2xx => action returns null => store records nothing => live response is returned as-is.
    assertThat(stored.get()).isNull();
    assertThat(result).isSameAs(entity);
  }

  @Test
  void replayRendersStoredRecordAsResponseEntity() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {});

    IdempotencyRecord existing =
        IdempotencyRecord.builder()
            .idempotencyKey("key-1")
            .fingerprint("fp")
            .responseBody("{\"status\":\"created\"}")
            .responseStatus(HttpStatus.CREATED.value())
            .processedAt(new Date())
            .build();
    when(idempotencyStore.execute(anyString(), anyString(), anyString(), any()))
        .thenReturn(new Result(existing, true));

    Object result = aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(result).isInstanceOf(ResponseEntity.class);
    ResponseEntity<?> response = (ResponseEntity<?>) result;
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.REPLAYED_HEADER))
        .isEqualTo("true");
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.IDEMPOTENCY_HEADER))
        .isEqualTo("key-1");
    assertThat(response.getBody()).isInstanceOf(Map.class);
    @SuppressWarnings("unchecked")
    Map<String, Object> replayedBody = (Map<String, Object>) response.getBody();
    assertThat(replayedBody).containsEntry("status", "created");
    // The advised method must not run on a replay.
    verify(joinPoint, never()).proceed();
  }

  @Test
  void failureFromAdvisedMethodIsUnwrappedAndRethrown() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {});
    IllegalStateException boom = new IllegalStateException("downstream blew up");
    when(joinPoint.proceed()).thenThrow(boom);
    runActionOnExecute();

    assertThatThrownBy(() -> aspect.checkIdempotency(joinPoint, idempotency)).isSameAs(boom);
  }

  /**
   * Stub the store once, recording every fingerprint it is called with. Re-stubbing inside a test
   * would re-invoke the prior answer with the matcher placeholders, so a single stub that
   * accumulates is used for tests that drive {@code checkIdempotency} more than once.
   */
  private void recordFingerprintsInto(java.util.List<String> sink) {
    when(idempotencyStore.execute(anyString(), anyString(), anyString(), any()))
        .thenAnswer(
            invocation -> {
              sink.add(invocation.getArgument(2));
              Supplier<IdempotencyRecord> action = invocation.getArgument(3);
              return new Result(action.get(), false);
            });
  }

  @Test
  void fingerprintIgnoresServletArgumentsAndCanonicalizesJsonBody() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("post");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.proceed()).thenReturn(ResponseEntity.ok("done"));

    java.util.List<String> fingerprints = new java.util.ArrayList<>();
    recordFingerprintsInto(fingerprints);

    // A servlet artifact (ignored) plus a raw JSON string with unsorted keys.
    ServletRequest servletArg = org.mockito.Mockito.mock(ServletRequest.class);
    when(joinPoint.getArgs()).thenReturn(new Object[] {servletArg, "{\"b\":[1,2],\"a\":1}"});
    aspect.checkIdempotency(joinPoint, idempotency);

    // Same payload with keys already sorted must canonicalize to the same fingerprint.
    when(joinPoint.getArgs()).thenReturn(new Object[] {"{\"a\":1,\"b\":[1,2]}"});
    aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(fingerprints).hasSize(2);
    assertThat(fingerprints.get(0)).isNotBlank().isEqualTo(fingerprints.get(1));
  }

  @Test
  void fingerprintDiffersForDifferentPayloads() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.proceed()).thenReturn(ResponseEntity.ok("done"));

    java.util.List<String> fingerprints = new java.util.ArrayList<>();
    recordFingerprintsInto(fingerprints);

    when(joinPoint.getArgs()).thenReturn(new Object[] {Map.of("amount", 10)});
    aspect.checkIdempotency(joinPoint, idempotency);

    when(joinPoint.getArgs()).thenReturn(new Object[] {Map.of("amount", 999)});
    aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(fingerprints).hasSize(2);
    assertThat(fingerprints.get(0)).isNotEqualTo(fingerprints.get(1));
  }

  @Test
  void freshResponseEntityPreservesOriginalHeaders() throws Throwable {
    stubHeaders("key-1", "tenant-1");
    when(httpServletRequest.getMethod()).thenReturn("POST");
    when(httpServletRequest.getRequestURI()).thenReturn("/orders");
    when(joinPoint.getArgs()).thenReturn(new Object[] {});
    HttpHeaders headers = new HttpHeaders();
    headers.add("X-Custom", "abc");
    ResponseEntity<String> entity = new ResponseEntity<>("ok", headers, HttpStatus.OK);
    when(joinPoint.proceed()).thenReturn(entity);
    runActionOnExecute();

    ResponseEntity<?> response =
        (ResponseEntity<?>) aspect.checkIdempotency(joinPoint, idempotency);

    assertThat(response.getHeaders().getFirst("X-Custom")).isEqualTo("abc");
    assertThat(response.getHeaders().getFirst(IdempotencyConstant.REPLAYED_HEADER))
        .isEqualTo("false");
  }
}

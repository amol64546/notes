package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.constants.CommonConstants;
import com.aidtaas.mobius.event.service.entity.HeadersHolder;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.Error;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.exceptions.RootCause;
import java.util.HashMap;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

@RequiredArgsConstructor
@Component
@Slf4j
public class ApiClientUtils {

  private final WebClient webClient;
  private final HeadersHolder headersHolder;

  public <T, R> Mono<Void> makeApiCall(HttpMethod method, String url, T requestBody) {
    WebClient.RequestBodySpec requestSpec = webClient.method(method).uri(url);
    requestSpec.header(CommonConstants.HEADER_AUTHORIZATION, headersHolder.getAuthorization());

    if (requestBody != null && method != HttpMethod.GET) {
      requestSpec.bodyValue(requestBody);
    }

    log.info("Making API call to {} with method {} and body {}", url, method, requestBody);

    return requestSpec.exchangeToMono(response -> {
      MediaType contentType = response.headers().contentType()
          .orElse(MediaType.TEXT_PLAIN);

      Mono<Object> bodyMono;
      if (contentType.isCompatibleWith(MediaType.APPLICATION_JSON)) {
        bodyMono = response.bodyToMono(Object.class);
      } else {
        bodyMono = response.bodyToMono(String.class);
      }

      return bodyMono.flatMap(body -> {
        if (response.statusCode().is2xxSuccessful()) {
          log.info("API call successful with status code {} and body {}", response.statusCode(),
              body);
          return Mono.<Void>empty();
        } else {
          log.error("API call failed with status code {} and body {}", response.statusCode(), body);
          Error error = Error.builder()
              .httpStatusCode(response.statusCode())
              .errorCode(Integer.parseInt(response.statusCode().value() + "000"))
              .build();
          if (contentType.isCompatibleWith(MediaType.TEXT_PLAIN)) {
            body = Map.of("error", body);
          }
          return Mono.error(new ApiException(error, new RootCause(body)));
        }
      }).onErrorMap(WebClientResponseException.class, ex -> {
        log.error("Error during API call", ex);
        return new ApiException(EventErrors.SERVICE_UNAVAILABLE);
      });
    });
  }
}
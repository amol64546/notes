package com.aidtaas.mobius.event.service.filter;

import com.aidtaas.mobius.event.service.constants.CommonConstants;
import com.aidtaas.mobius.event.service.entity.HeadersHolder;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.utils.JwtUtil;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

@Component
@Slf4j
@RequiredArgsConstructor
public class RequestFilter implements WebFilter {

  private final HeadersHolder headersHolder;
  private final ObjectMapper objectMapper;

  @Override
  public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
    String path = exchange.getRequest().getURI().getPath();

    // Skip requests with endpoint path containing "swagger"
    if (CommonConstants.DEFAULT_SKIP_PATHS.stream().anyMatch(path::contains)) {
      return chain.filter(exchange);
    }

    // Extract authorization header and set it in HeadersHolder
    headersHolder.setAuthorization(
        exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION));

    return JwtUtil.extractToken(exchange)
        .switchIfEmpty(Mono.error(new ApiException(EventErrors.EMPTY_TOKEN)))
        .flatMap(token -> JwtUtil.extractPayload(token)
            .doOnNext(payload -> exchange.getAttributes().put("jwtPayload", payload))
            .then()
        )
        .then(chain.filter(exchange))
        .onErrorResume(ApiException.class, ex -> {
          if (ex.getRootCause() != null && ex.getRootCause().message() != null) {
            ex.getError().setRootCause(Map.of("error", ex.getRootCause().message()));
          }
          ex.getError().setTimestamp(System.currentTimeMillis());
          ex.getError().setOrigin(CommonConstants.SERVICE_NAME);
          return Mono.fromCallable(() -> objectMapper.writeValueAsBytes(ex.getError()))
              .onErrorResume(e -> Mono.error(new ApiException(EventErrors.SERVICE_UNAVAILABLE)))
              .flatMap(errorBytes -> {
                DataBuffer buffer = exchange.getResponse()
                    .bufferFactory()
                    .wrap(errorBytes);
                exchange.getResponse().setStatusCode(ex.getError().getHttpStatusCode());
                exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
                return exchange.getResponse().writeWith(Mono.just(buffer));
              });
        });
  }
}

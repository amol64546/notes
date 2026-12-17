package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.entity.TokenBody;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.exceptions.RootCause;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.springframework.http.HttpHeaders;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

public class JwtUtil {

  // Utility method to decode Base64 URL
  public static Mono<String> decodeBase64Url(String encodedString) {
    return Mono.fromSupplier(() -> {
      String base64Url = encodedString.replace('-', '+').replace('_', '/');
      int padding = base64Url.length() % 4;
      if (padding > 0) {
        base64Url += "=".repeat(4 - padding);
      }
      byte[] decodedBytes = Base64.getDecoder().decode(base64Url);
      return new String(decodedBytes, StandardCharsets.UTF_8);
    });
  }

  // Method to extract payload from JWT
public static Mono<TokenBody> extractPayload(String token) {
  return Mono.defer(() -> {
    String[] parts = token.split("\\.");
    if (parts.length != 3) {
      return Mono.error(new ApiException(EventErrors.INVALID_TOKEN,
          new RootCause("Invalid JWT token format. Expected 3 parts separated by '.'")));
    }
    return decodeBase64Url(parts[1])
        .flatMap(payload -> {
          try {
            TokenBody tokenBody = new ObjectMapper().readValue(payload, TokenBody.class);
            return Mono.just(tokenBody);
          } catch (Exception e) {
            return Mono.error(new ApiException(EventErrors.INVALID_TOKEN,
                new RootCause("Failed to extract payload from JWT token: " + e.getMessage())));
          }
        });
  });
}

  public static Mono<String> extractToken(ServerWebExchange exchange) {
    return Mono.fromSupplier(() -> {
      HttpHeaders headers = exchange.getRequest().getHeaders();
      String authHeader = headers.getFirst(HttpHeaders.AUTHORIZATION);

      if (authHeader != null && authHeader.startsWith("Bearer ")) {
        return authHeader.substring(7);
      }
      return null;
    });
  }
}

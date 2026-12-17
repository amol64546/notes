package com.aidtaas.mobius.event.service.utils;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.ByteArrayInputStream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Component
@RequiredArgsConstructor
public class ReactiveJsonParser {

  private final ObjectMapper objectMapper;

  public Mono<JsonNode> parseReactive(String json) {
    return Mono.<JsonNode>fromCallable(() -> {
          try (JsonParser parser = objectMapper.getFactory().createParser(
              new ByteArrayInputStream(json.getBytes()))) {
            return objectMapper.readTree(parser);
          }
        })
        .subscribeOn(Schedulers.boundedElastic());
  }
}
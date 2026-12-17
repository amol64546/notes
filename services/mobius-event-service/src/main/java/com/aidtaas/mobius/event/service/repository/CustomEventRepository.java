package com.aidtaas.mobius.event.service.repository;

import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Pageable;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface CustomEventRepository {

  Flux<Event> findAllWithFiltersAndProjection(
      MultiValueMap<String, String> filters,
      Set<String> fields,
      Pageable pageable,
      Boolean ownedOnly, HeaderResponse headerResponse
  );

  Mono<Long> countWithFilters(MultiValueMap<String, String> filters,
      Boolean ownedOnly, HeaderResponse headerResponse);
}
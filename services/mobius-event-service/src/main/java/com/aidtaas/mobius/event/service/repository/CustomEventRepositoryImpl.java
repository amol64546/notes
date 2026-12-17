package com.aidtaas.mobius.event.service.repository;

import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import com.aidtaas.mobius.event.service.utils.EventUtils;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.ReactiveMongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class CustomEventRepositoryImpl implements CustomEventRepository {

  private final ReactiveMongoTemplate mongoTemplate;

  @Override
  public Flux<Event> findAllWithFiltersAndProjection(
      MultiValueMap<String, String> filters, Set<String> fields,
      Pageable pageable, Boolean ownedOnly, HeaderResponse headerResponse) {

    Query query = new Query();

    // Apply access control filters first if ownedOnly is true
    if (Boolean.TRUE.equals(ownedOnly)) {
      query.addCriteria(Criteria.where("tenantId").is(headerResponse.requesterId()));
    } else {
      EventUtils.applyAccessControlFilters(query, headerResponse);
    }

    // Apply other filters
    EventUtils.applyFilters(filters, query);

    // Apply projection
    if (ObjectUtils.isNotEmpty(fields)) {
      fields.forEach(query.fields()::include);

      if (!fields.contains("id") && !fields.contains("_id")) {
        query.fields().exclude("_id");
      }
    }

    // Apply pagination
    query.with(pageable);
    log.info("Running findAllWithFiltersAndProjection query: {}", query);

    return mongoTemplate.find(query, Event.class);
  }


  @Override
  public Mono<Long> countWithFilters(MultiValueMap<String, String> filters,
      Boolean ownedOnly, HeaderResponse headerResponse) {
    Query query = new Query();

    // Apply same filters as above for count
    EventUtils.applyFilters(filters, query);
    log.info("Running countWithFilters query: {}", query);
    return mongoTemplate.count(query, Event.class);
  }


}

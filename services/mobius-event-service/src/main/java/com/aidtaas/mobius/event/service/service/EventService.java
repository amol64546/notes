package com.aidtaas.mobius.event.service.service;

import com.aidtaas.mobius.event.service.Mappers.EventMapper;
import com.aidtaas.mobius.event.service.dto.CreateEventRequestDto;
import com.aidtaas.mobius.event.service.dto.Pageable;
import com.aidtaas.mobius.event.service.dto.UpdateEventRequestDto;
import com.aidtaas.mobius.event.service.enums.AccessType;
import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import com.aidtaas.mobius.event.service.repository.EventRepository;
import com.aidtaas.mobius.event.service.utils.AccessibilityUtils;
import com.aidtaas.mobius.event.service.utils.EventUtils;
import com.aidtaas.mobius.event.service.utils.NodeRelationUtils;
import com.aidtaas.mobius.event.service.utils.ValidationUtils;
import java.util.Collections;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.stereotype.Service;
import org.springframework.util.MultiValueMap;
import reactor.core.publisher.Mono;

@Service
@Slf4j
@RequiredArgsConstructor
public class EventService {

  private final EventRepository eventRepository;
  private final EventMapper eventMapper;
  private final ValidationUtils validationUtils;
  private final AccessibilityUtils accessibilityUtils;
  private final NodeRelationUtils nodeRelationUtils;

  public Mono<Event> createEvent(CreateEventRequestDto createRequest,
      HeaderResponse headerResponse) {

    return validationUtils.existEventByName(createRequest.getName())
        .then(Mono.defer(() -> {
          Event event = eventMapper.toEvent(createRequest);

          // Check if the node is accessible and chain it reactively
          return accessibilityUtils.nodeAccessibility(event)
              .then(Mono.defer(() -> {
                event.setTenantId(headerResponse.requesterId());
                event.setTenantsWithReadAccess(Collections.singleton(headerResponse.requesterId()));
                event.setTenantsWithWriteAccess(
                    Collections.singleton(headerResponse.requesterId()));
                event.setTenantsWithExecuteAccess(
                    Collections.singleton(headerResponse.requesterId()));
                return eventRepository.save(event);
              }))
              .flatMap(savedEvent -> {
                    nodeRelationUtils.createNodeRelation(savedEvent); // fire-and-forget
                    return Mono.just(savedEvent);
                  }
              );
        }));
  }

  public Mono<Event> getEventById(String id, HeaderResponse headerResponse) {
    return validationUtils.existEventById(id)
        .flatMap(existingEvent ->
            accessibilityUtils.eventAccessibility(existingEvent, headerResponse, AccessType.READ)
                .then(Mono.just(existingEvent))
        );
  }

  public Mono<Page<Event>> getAllEvents(Pageable pageable, MultiValueMap<String, String> filters,
      Set<String> fields, Boolean ownedOnly, HeaderResponse headerResponse) {
    filters = EventUtils.filterSanitized(filters);

    log.info(
        "Fetching all events with filters: {}, fields: {}, ownedOnly: {}, Pageable request: {}",
        filters, fields, ownedOnly, pageable);
    // Get data and count in parallel
    org.springframework.data.domain.Pageable pageableRequest =
        EventUtils.getPageable(pageable);
    return Mono.zip(
        eventRepository.findAllWithFiltersAndProjection(filters, fields, pageableRequest, ownedOnly,
                headerResponse)
            .collectList(),
        eventRepository.countWithFilters(filters, ownedOnly, headerResponse)
    ).map(tuple -> new PageImpl<>(tuple.getT1(), pageableRequest, tuple.getT2()));
  }


  public Mono<Event> updateEvent(String id, UpdateEventRequestDto updateRequest,
      HeaderResponse headerResponse) {
    return validationUtils.existEventById(id)
        .flatMap(existingEvent ->
            accessibilityUtils.eventAccessibility(existingEvent, headerResponse, AccessType.WRITE)
                .then(Mono.defer(() -> {
                  eventMapper.updateEventFromRequest(updateRequest, existingEvent);
                  return Mono.just(existingEvent);
                }))
        )
        .flatMap(existingEvent ->
            Mono.defer(() -> {
              if (updateRequest.getNodeId() != null || updateRequest.getNodeType() != null) {
                return accessibilityUtils.nodeAccessibility(existingEvent)
                    .then(eventRepository.save(existingEvent));
              }
              return eventRepository.save(existingEvent);
            })
        )
        .flatMap(savedEvent -> {
          if (updateRequest.getNodeId() != null || updateRequest.getNodeType() != null) {
            nodeRelationUtils.deleteNodeToNodeRelation(savedEvent); // fire-and-forget
            nodeRelationUtils.createNodeRelation(savedEvent);       // fire-and-forget
          }
          return Mono.just(savedEvent);
        });
  }

  public Mono<Void> deleteEvent(String id, HeaderResponse headerResponse) {
    return validationUtils.existEventById(id)
        .flatMap(existingEvent -> accessibilityUtils.isTenantOwner(existingEvent, headerResponse)
            .then(eventRepository.deleteById(id)
                .doOnSuccess(success -> log.info("Event deleted successfully with id: {}", id))
                .then(Mono.just(existingEvent))))
        .flatMap(deleteEvent -> {
          nodeRelationUtils.deleteNodeRelation(deleteEvent); // fire-and-forget
          return Mono.empty();
        })
        .then()
        .doOnError(error -> log.error("Error deleting event with id: {}", id, error));
  }

  public Mono<String> updateEventStatus(String id, boolean active, HeaderResponse headerResponse) {
    return validationUtils.existEventById(id)
        .flatMap(existingEvent ->
            accessibilityUtils.isTenantOwner(existingEvent, headerResponse)
                .then(Mono.defer(() -> {
                  existingEvent.setActive(active);
                  return eventRepository.save(existingEvent);
                }))
        )
        .map(savedEvent -> "Event " + (active ? "activated" : "deactivated") + " successfully");
  }


}

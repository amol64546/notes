package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.enums.AccessType;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import com.aidtaas.mobius.event.service.repository.EventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
@Slf4j
public class ValidationUtils {

  private final EventRepository eventRepository;
  private final AccessibilityUtils accessibilityUtils;

  public Mono<Event> existEventById(String id) {
    return eventRepository.findById(id)
        .switchIfEmpty(Mono.defer(() -> {
          log.error("Event not found with id: {}", id);
          return Mono.error(new ApiException(EventErrors.NOT_FOUND));
        }));
  }

  public Mono<Void> existEventByName(String name) {
    return eventRepository.findByName(name)
        .flatMap(existingEvent -> {
          log.error("Event already exists with name: {}", name);
          return Mono.error(new ApiException(EventErrors.EVENT_EXISTS));
        });

  }

    public Mono<Event> validateEventSubscription(String id, HeaderResponse headerResponse) {
        return existEventById(id)
                .flatMap(event ->
                        accessibilityUtils.eventAccessibility(event, headerResponse, AccessType.EXECUTE)
                                .then(Mono.defer(() -> {
                                    if (!event.isActive()) {
                                        log.warn("Event with id {} is not active", id);
                                        return Mono.error(new ApiException(EventErrors.EVENT_NOT_ACTIVE));
                                    }
                                    return Mono.just(event);
                                }))
                );
    }
}

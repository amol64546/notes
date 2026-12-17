package com.aidtaas.mobius.event.service.controllers;

import com.aidtaas.mobius.event.service.dto.AccessibilityStatusKafkaDto;
import com.aidtaas.mobius.event.service.enums.AccessType;
import com.aidtaas.mobius.event.service.enums.AccessibilityStatus;
import com.aidtaas.mobius.event.service.enums.RequesterType;
import com.aidtaas.mobius.event.service.repository.EventRepository;
import com.aidtaas.mobius.event.service.service.AccessibilityService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
@Hidden
@Slf4j
public class AccessibilityController {

  private final EventRepository eventRepository;
  private final AccessibilityService accessibilityService;

  @PostMapping("/v1.0/events/metadata/update")
  public Mono<Void> setMetadata(@RequestBody AccessibilityStatusKafkaDto dto) {
    log.info("Received accessibility status update request: {}", dto);

    if (ObjectUtils.isEmpty(dto) || ObjectUtils.isEmpty(dto.getNodeId())) {
      log.warn("Invalid accessibility status update request");
      return Mono.empty();
    }

    return eventRepository.findById(dto.getNodeId())
        .switchIfEmpty(Mono.defer(() -> {
          log.warn("Event not found for nodeId: {}", dto.getNodeId());
          return Mono.empty();
        }))
        .flatMap(event -> {
          AccessibilityStatus status = dto.getStatus();
          AccessType accessType = AccessType.valueOf(dto.getAccessType().toUpperCase());
          String requesterId = dto.getRequesterId();
          RequesterType requesterType = RequesterType.valueOf(
              dto.getRequesterType().toUpperCase());

          log.info(
              "Processing accessibility status: {}, for event: {}, requesterId: {}, accessType: {}, requesterType: {}",
              status, event.getId(), requesterId, accessType, requesterType);

          if (AccessibilityStatus.APPROVED.name().equalsIgnoreCase(status.name())) {
            accessibilityService
                .updateEventAccessibility.get(requesterType)
                .accept(event, requesterId, accessType);
          } else {
            accessibilityService
                .removeEventAccessibility.get(requesterType)
                .accept(event, requesterId, accessType);
          }

          return eventRepository.save(event).then();
        });
  }


}

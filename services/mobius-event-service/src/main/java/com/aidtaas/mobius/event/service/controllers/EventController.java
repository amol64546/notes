package com.aidtaas.mobius.event.service.controllers;

import com.aidtaas.mobius.event.service.dto.CreateEventRequestDto;
import com.aidtaas.mobius.event.service.dto.Pageable;
import com.aidtaas.mobius.event.service.dto.UpdateEventRequestDto;
import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import com.aidtaas.mobius.event.service.service.DataStreamingService;
import com.aidtaas.mobius.event.service.service.EventService;
import com.aidtaas.mobius.event.service.service.GenericStreamingService;
import com.aidtaas.mobius.event.service.service.StreamingService;
import com.aidtaas.mobius.event.service.utils.HeaderUtils;
import io.swagger.v3.oas.annotations.Hidden;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/v1.0/events")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Event Controller", description = "APIs for managing events")
public class EventController {

  private final EventService eventService;
  private final HeaderUtils headerUtils;
  private final StreamingService streamingService;
  private final DataStreamingService dataStreamingService;
  private final GenericStreamingService genericStreamingService;

  // POST - Create new event
  @PostMapping
  public Mono<ResponseEntity<Event>> createEvent(
    @Valid @RequestBody CreateEventRequestDto createRequest,
    ServerWebExchange exchange) {
    log.info("Creating new event with request: {}", createRequest);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.createEvent(createRequest, headerResponse)
      .map(savedEvent -> ResponseEntity.status(HttpStatus.CREATED).body(savedEvent));
  }

  // GET event by ID
  @GetMapping("/{id}")
  public Mono<ResponseEntity<Event>> getEventById(@PathVariable String id,
                                                  ServerWebExchange exchange) {
    log.info("Fetching event with ID: {}", id);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.getEventById(id, headerResponse)
      .map(ResponseEntity::ok);
  }

  // GET all events
  @GetMapping
  public Mono<Page<Event>> getAllEvents(
    @ModelAttribute Pageable pageable,
    @RequestParam(required = false) MultiValueMap<String, String> filters,
    @RequestParam(required = false) Set<String> fields,
    @RequestParam(defaultValue = "false") Boolean ownedOnly,
    ServerWebExchange exchange) {

    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.getAllEvents(pageable, filters, fields, ownedOnly, headerResponse);
  }

  @GetMapping(value = "/{id}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> stream(
    @PathVariable String id,
    @RequestParam Map<String, String> filters,
    ServerWebExchange exchange) {
    log.info("GET /{}/streams called", id);
    log.info("Received eventId: {}, filters: {}", id, filters);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return streamingService.streamFromTopic(id, filters, headerResponse);
  }

  @GetMapping(value = "/{id}/stream/data", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> streamData(
    @PathVariable String id,
    @RequestParam Map<String, String> filters,
    ServerWebExchange exchange) {
    log.info("GET /{}/streams/data called", id);
    log.info("Received eventId: {}, filters: {}", id, filters);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return dataStreamingService.streamDataFromTopic(id, filters, headerResponse);
  }

  @GetMapping(value = "/{id}/stream/generic", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> streamDataGeneric(
    @PathVariable String id,
    @RequestParam Map<String, String> filters,
    ServerWebExchange exchange) {
    log.info("GET /{}/streams/generic called", id);
    log.info("Received eventId: {}, filters: {}", id, filters);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return genericStreamingService.streamDataFromTopic(id, filters, headerResponse);
  }


  // PATCH - Update event
  @PatchMapping("/{id}")
  public Mono<ResponseEntity<Event>> updateEvent(@PathVariable String id,
                                                 @RequestBody UpdateEventRequestDto updateRequest,
                                                 ServerWebExchange exchange) {
    log.info("Updating event with ID: {} and request: {}", id, updateRequest);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.updateEvent(id, updateRequest, headerResponse)
      .map(ResponseEntity::ok);
  }

  // DELETE event
  @DeleteMapping("/{id}")
  public Mono<ResponseEntity<Map<String, String>>> deleteEvent(@PathVariable String id,
                                                               ServerWebExchange exchange) {
    log.info("Deleting event with ID: {}", id);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.deleteEvent(id, headerResponse)
      .then(Mono.just(ResponseEntity.ok(Map.of("message", "Event deleted successfully"))));
  }

  @PatchMapping("/{id}/active")
  public Mono<ResponseEntity<Map<String, String>>> updateEventStatus(
    @PathVariable String id,
    @RequestParam boolean active,
    ServerWebExchange exchange) {
    log.info("Updating event status for ID: {} to active: {}", id, active);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return eventService.updateEventStatus(id, active, headerResponse)
      .map(message -> ResponseEntity.ok(Map.of("message", message)));
  }

  // STREAM - Stream data from a runtime-provided Kafka topic
  @Hidden
  @GetMapping(value = "{topic}/stream/runtime", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  public Flux<String> streamFromRuntimeTopic(
    @PathVariable String topic,
    @RequestParam(required = false) Map<String, String> filters,
    ServerWebExchange exchange) {
    log.info("Streaming from runtime topic: {} with filters: {}", topic, filters);
    HeaderResponse headerResponse = headerUtils.createHeaderResponse(exchange);
    return genericStreamingService.streamFromRuntimeTopic(topic, filters, headerResponse);
  }
}

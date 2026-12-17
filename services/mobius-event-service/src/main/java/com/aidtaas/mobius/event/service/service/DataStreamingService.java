package com.aidtaas.mobius.event.service.service;

import com.aidtaas.mobius.event.service.config.KafkaProperties;
import com.aidtaas.mobius.event.service.constants.CommonConstants;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import com.aidtaas.mobius.event.service.utils.ReactiveJsonParser;
import com.aidtaas.mobius.event.service.utils.ValidationUtils;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverOptions;

import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
@RequiredArgsConstructor
public class DataStreamingService {

    private final ReceiverOptions<String, String> receiverOptions;
    private final KafkaProperties kafkaProperties;
    private final ReactiveJsonParser reactiveJsonParser;
    private final ValidationUtils validationUtils;

    // Map to store broadcast sinks for targettingFramework
    private final Map<String, Sinks.Many<String>> dataTopicSinks = new ConcurrentHashMap<>();
    // Map to store disposables for proper cleanup
    private final Map<String, Disposable> dataDisposables = new ConcurrentHashMap<>();


    @PostConstruct
    public void initializeStreams() {
        this.initializeStreamForType(CommonConstants.TF_DB_NAME);
    }

    private void initializeStreamForType(String dbName) {
        String topicName = kafkaProperties.getDataTopic();
        log.info("Initializing shared stream for topic: {}", topicName);

        // Create a multicast sink with replay for late subscribers
        Sinks.Many<String> sink = Sinks.many().multicast().directBestEffort();
        dataTopicSinks.put(dbName, sink);

        // Create unique group ID for each topic to ensure we get all messages
        ReceiverOptions<String, String> options = receiverOptions
                .consumerProperty("group.id",
                        "streaming-group-" + dbName + "-" + System.currentTimeMillis())
                .subscription(Collections.singleton(topicName))
                .addAssignListener(partitions ->
                        log.info("Assigned partitions for {}: {}", dbName, partitions))
                .addRevokeListener(partitions ->
                        log.info("Revoked partitions for {}: {}", dbName, partitions));

        KafkaReceiver<String, String> receiver = KafkaReceiver.create(options);

        // Start consuming and broadcasting messages - store the disposable for cleanup
        Disposable disposable = receiver.receive()
                .doOnNext(msg -> log.debug("Broadcasting message from {}: {}", dbName, msg.value()))
                .doOnError(error -> log.error("Error in Kafka stream for {}", dbName, error))
                .onErrorContinue((error, obj) ->
                        log.warn("Continuing after error in {}: {}", dbName, error.getMessage()))
                .subscribe(
                        message -> emitMessageSafely(sink, message.value(), dbName),
                        error -> {
                            log.error("Stream error for {}", dbName, error);
                            // Try to emit error only if sink is not terminated
                            if (sink.currentSubscriberCount() != 0) {
                                sink.tryEmitError(error);
                            }
                        },
                        () -> {
                            log.info("Stream completed for {}", dbName);
                            sink.tryEmitComplete();
                        }
                );

        dataDisposables.put(dbName, disposable);
    }

    public Flux<String> streamDataFromTopic(String id, Map<String, String> filters,
                                            HeaderResponse headerResponse) {
        return validationUtils.validateEventSubscription(id, headerResponse)
                .flatMapMany(event -> setupFiltersAndStreamData(event, filters, headerResponse));
    }


    private Flux<String> setupFiltersAndStreamData(Event event, Map<String, String> filters,
                                                   HeaderResponse headerResponse) {
        String tableName = String.format("t_%s_t", event.getNodeId());
        filters.put("table", tableName);

        log.info("Client with tenantId: {} subscribing to stream for table: {}",
                headerResponse.requesterId(), tableName);

        Sinks.Many<String> sink = dataTopicSinks.get(CommonConstants.TF_DB_NAME);
        if (sink == null) {
            log.error("Stream not initialized for db: {}", CommonConstants.TF_DB_NAME);
            return Flux.error(new ApiException(EventErrors.STREAM_NOT_INITIALIZED));
        }

        return sink.asFlux()
                .flatMap(record -> matchFilters(record, filters)
                        .filter(Boolean.TRUE::equals)
                        .map(__ -> record)
                )
                .onBackpressureDrop(dropped ->
                        log.warn("Dropped message due to backpressure for {}: {}", tableName, dropped))
                .doOnSubscribe(
                        subscription -> log.info(
                                "Client with tenantId: {} subscribed to stream for tableName: {}",
                                headerResponse.requesterId(), tableName))
                .doOnCancel(
                        () -> log.info("Client with tenantId: {} cancelled subscription for tableName: {}",
                                headerResponse.requesterId(), tableName))
                .doOnTerminate(
                        () -> log.info("Client with tenantId: {} terminated subscription for tableName: {}",
                                headerResponse.requesterId(), tableName))
                .onErrorResume(error -> {
                    log.warn("Error in client with tenantId: {} stream for {}: {}",
                            headerResponse.requesterId(), tableName, error.getMessage());
                    return Flux.empty();
                })
                .doOnComplete(() -> log.info("Client with tenantId: {} stream completed for tableName: {}",
                        headerResponse.requesterId(), tableName))
                .doOnError(error -> {
                    log.error("Error in client with tenantId: {} stream for tableName {}: {}",
                            headerResponse.requesterId(), tableName, error.getMessage());
                    // Emit error to the sink if it is not terminated
                    if (sink.currentSubscriberCount() != 0) {
                        sink.tryEmitError(error);
                    }
                });
    }


    private void emitMessageSafely(Sinks.Many<String> sink, String message,
                                   String dbName) {
        // Check if there are any active subscribers
        if (sink.currentSubscriberCount() == 0) {
            log.debug("No active subscribers for {}, skipping message", dbName);
            return;
        }

        Sinks.EmitResult result = sink.tryEmitNext(message);

        switch (result) {
            case OK -> log.debug("Successfully emitted message for {}", dbName);
            case FAIL_ZERO_SUBSCRIBER -> log.debug("No subscribers for {}, message dropped", dbName);
            case FAIL_OVERFLOW -> log.warn("Buffer overflow for {}, message dropped", dbName);
            case FAIL_CANCELLED -> {
                log.debug("Sink cancelled for {}, recreating sink", dbName);
                recreateSinkForType(dbName);
            }
            case FAIL_TERMINATED -> {
                log.warn("Sink terminated for {}, recreating sink", dbName);
                recreateSinkForType(dbName);
            }
            case FAIL_NON_SERIALIZED -> log.warn("Non-serialized emission for {}", dbName);
        }
    }

    private synchronized void recreateSinkForType(String dbName) {
        log.info("Recreating sink for nodeType: {}", dbName);

        // Create new sink
        Sinks.Many<String> newSink = Sinks.many().multicast().directBestEffort();
        dataTopicSinks.put(dbName, newSink);

        log.info("Successfully recreated sink for nodeType: {}", dbName);
    }


    public Mono<Boolean> matchFilters(String json, Map<String, String> filters) {
        return reactiveJsonParser.parseReactive(json)
                .map(node -> {
                    for (Map.Entry<String, String> filter : filters.entrySet()) {
                        if (!findAndMatch(node, filter.getKey(), filter.getValue())) {
                            return false;
                        }
                    }
                    return true;
                })
                .onErrorResume(e -> {
                    log.error("Error parsing JSON: {}", e.getMessage());
                    return Mono.just(false);
                });
    }

    // Recursively search for the key and match its value (case-insensitive)
    private boolean findAndMatch(JsonNode node, String key, String expectedValue) {
        if (node.isObject()) {
            for (Iterator<Entry<String, JsonNode>> it = node.fields(); it.hasNext(); ) {
                var field = it.next();
                if (field.getKey().equalsIgnoreCase(key)) {
                    if (expectedValue.equalsIgnoreCase(field.getValue().asText())) {
                        return true;
                    }
                }
                if (findAndMatch(field.getValue(), key, expectedValue)) {
                    return true;
                }
            }
        } else if (node.isArray()) {
            for (JsonNode item : node) {
                if (findAndMatch(item, key, expectedValue)) {
                    return true;
                }
            }
        }
        return false;
    }

    @PreDestroy
    public void cleanup() {
        log.info("Shutting down Kafka streaming service");

        // Complete all sinks
        dataTopicSinks.values().forEach(sink -> {
            try {
                sink.tryEmitComplete();
            } catch (Exception e) {
                log.warn("Error completing sink", e);
            }
        });

        // Dispose all Kafka receiver subscriptions
        dataDisposables.values().forEach(disposable -> {
            try {
                if (!disposable.isDisposed()) {
                    disposable.dispose();
                    log.info("Disposed Kafka receiver subscription");
                }
            } catch (Exception e) {
                log.warn("Error disposing Kafka receiver", e);
            }
        });

        dataTopicSinks.clear();
        dataDisposables.clear();
    }
}

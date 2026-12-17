package com.aidtaas.mobius.event.service.service;

import com.aidtaas.mobius.event.service.constants.CommonConstants;
import com.aidtaas.mobius.event.service.entity.TopicStreamState;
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
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import reactor.kafka.receiver.KafkaReceiver;
import reactor.kafka.receiver.ReceiverOptions;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.Collections;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;

@Service
@Slf4j
@RequiredArgsConstructor
public class GenericStreamingService {

  private final ReceiverOptions<String, String> receiverOptions;
  private final ReactiveJsonParser reactiveJsonParser;
  private final ValidationUtils validationUtils;

  // Map to store broadcast sinks for targettingFramework
  private final Map<String, Sinks.Many<String>> dataTopicSinks = new ConcurrentHashMap<>();

  private final Map<String, Sinks.Many<String>> topicSinks = new ConcurrentHashMap<>();
  // Map to store disposables for proper cleanup
  private final Map<String, Disposable> dataDisposables = new ConcurrentHashMap<>();

  @Value("#{${event.property.generic-stream-node-topic-map}}")
  private Map<String, String> nodeTopicMap;

  private final Map<String, TopicStreamState> topicStreams = new ConcurrentHashMap<>();

  @PostConstruct
  public void initializeStreams() {
    nodeTopicMap.forEach(this::initializeStreamForType);
  }


  private void initializeStreamForType(String nodeId, String topicName) {

    // Create a multicast sink with replay for late subscribers
    Sinks.Many<String> sink = Sinks.many().multicast().directBestEffort();
    dataTopicSinks.put(nodeId, sink);

    // Create unique group ID for each topic to ensure we get all messages
    ReceiverOptions<String, String> options = receiverOptions
      .consumerProperty("group.id",
        "streaming-group-" + nodeId + "-" + System.currentTimeMillis())
      .subscription(Collections.singleton(topicName))
      .addAssignListener(partitions ->
        log.info("Assigned partitions for {}: {}", nodeId, partitions))
      .addRevokeListener(partitions ->
        log.info("Revoked partitions for {}: {}", nodeId, partitions));

    KafkaReceiver<String, String> receiver = KafkaReceiver.create(options);

    // Start consuming and broadcasting messages - store the disposable for cleanup
    Disposable disposable = receiver.receive()
      .doOnNext(msg -> log.debug("Broadcasting message from {}: {}", nodeId, msg.value()))
      .doOnError(error -> log.error("Error in Kafka stream for {}", nodeId, error))
      .onErrorContinue((error, obj) ->
        log.warn("Continuing after error in {}: {}", nodeId, error.getMessage()))
      .subscribe(
        message -> emitMessageSafely(sink, message.value(), nodeId),
        error -> {
          log.error("Stream error for {}", nodeId, error);
          // Try to emit error only if sink is not terminated
          if (sink.currentSubscriberCount() != 0) {
            sink.tryEmitError(error);
          }
        },
        () -> {
          log.info("Stream completed for {}", nodeId);
          sink.tryEmitComplete();
        }
      );

    dataDisposables.put(nodeId, disposable);
  }

  private TopicStreamState initializeStreamForTopic(String topicName) {

    Sinks.Many<String> sink = Sinks.many().multicast().directBestEffort();
    Sinks.One<Boolean> readySignal = Sinks.one();

    String groupId = "streaming-group-" + topicName;

    ReceiverOptions<String, String> options = receiverOptions
      .consumerProperty(ConsumerConfig.GROUP_ID_CONFIG, groupId)
      .subscription(Collections.singleton(topicName))
      .addAssignListener(partitions -> {
        log.info("Assigned partitions. topic={}, groupId={}, partitions={}",
          topicName, groupId, partitions);

        if (!partitions.isEmpty()) {
          readySignal.tryEmitValue(true);
        }
      })
      .addRevokeListener(partitions -> {
        log.warn("Revoked partitions. topic={}, groupId={}, partitions={}",
          topicName, groupId, partitions);
      });

    KafkaReceiver<String, String> receiver = KafkaReceiver.create(options);

    Disposable disposable = receiver.receive()
      .doOnNext(record ->
        log.debug("Received record. topic={}, partition={}, offset={}",
          record.topic(), record.partition(), record.offset()))
      .retryWhen(
        Retry.backoff(Long.MAX_VALUE, Duration.ofSeconds(1))
          .maxBackoff(Duration.ofSeconds(30))
          .doBeforeRetry(signal ->
            log.warn("Retrying Kafka receiver. topic={}, reason={}",
              topicName, signal.failure().getMessage()))
      )
      .subscribe(
        record -> {
          emitMessageSafely(sink, record.value(), topicName);

          // Only if manual ack is expected in your receiverOptions.
          record.receiverOffset().acknowledge();
        },
        error -> {
          log.error("Kafka receiver failed. topic={}", topicName, error);

          // Do not usually terminate shared sink here.
          readySignal.tryEmitError(error);
        },
        () -> log.info("Kafka receiver completed. topic={}", topicName)
      );

    return new TopicStreamState(sink, readySignal, disposable);
  }

  public Flux<String> streamDataFromTopic(String id, Map<String, String> filters,
                                          HeaderResponse headerResponse) {
    return validationUtils.validateEventSubscription(id, headerResponse)
      .flatMapMany(event -> setupFiltersAndStreamData(event, filters, headerResponse));
  }


  private Flux<String> setupFiltersAndStreamData(Event event, Map<String, String> filters,
                                                 HeaderResponse headerResponse) {

    log.info("Client with tenantId: {} subscribing to stream}",
      headerResponse.requesterId());

    Sinks.Many<String> sink = dataTopicSinks.get(event.getNodeId());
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
        log.warn("Dropped message due to backpressure for {}", dropped))
      .doOnSubscribe(
        subscription -> log.info(
          "Client with tenantId: {} subscribed to stream",
          headerResponse.requesterId()))
      .doOnCancel(
        () -> log.info("Client with tenantId: {} cancelled subscription",
          headerResponse.requesterId()))
      .doOnTerminate(
        () -> log.info("Client with tenantId: {} terminated subscription",
          headerResponse.requesterId()))
      .onErrorResume(error -> {
        log.warn("Error in client with tenantId: {} stream for {}",
          headerResponse.requesterId(), error.getMessage());
        return Flux.empty();
      })
      .doOnComplete(() -> log.info("Client with tenantId: {} stream completed",
        headerResponse.requesterId()))
      .doOnError(error -> {
        log.error("Error in client with tenantId: {} stream for tableName {}",
          headerResponse.requesterId(), error.getMessage());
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

  public synchronized TopicStreamState enableStreamForTopic(String topic) {
    TopicStreamState existing = topicStreams.get(topic);

    if (existing != null) {
      log.info("Stream already enabled for topic: {}", topic);
      return existing;
    }

    TopicStreamState state = initializeStreamForTopic(topic);
    topicStreams.put(topic, state);

    log.info("Stream initialization started for topic: {}", topic);
    return state;
  }

  // Stream data from a runtime-provided Kafka topic
  public Flux<String> streamFromRuntimeTopic(
    String topic,
    Map<String, String> filters,
    HeaderResponse headerResponse
  ) {

    log.info("Client with tenantId: {} subscribing to topic: {}",
      headerResponse.requesterId(), topic);

    TopicStreamState state = enableStreamForTopic(topic);

    return state.getReadySignal().asMono()
      .timeout(Duration.ofSeconds(15))
      .thenMany(
        state.getSink().asFlux()
          .flatMap(record -> matchFilters(record, filters)
            .filter(Boolean.TRUE::equals)
            .map(__ -> record)
          )
          .onBackpressureDrop(dropped ->
            log.warn("Dropped message due to backpressure. topic={}", topic))
      )
      .doOnSubscribe(subscription ->
        log.info("Client waiting for stream readiness. tenantId={}, topic={}",
          headerResponse.requesterId(), topic))
      .doOnCancel(() ->
        log.info("Client cancelled stream. tenantId={}, topic={}",
          headerResponse.requesterId(), topic))
      .onErrorResume(TimeoutException.class, error -> {
        log.warn("Kafka stream not ready within timeout. tenantId={}, topic={}",
          headerResponse.requesterId(), topic);

        return Flux.error(new ApiException(EventErrors.STREAM_NOT_INITIALIZED));
      })
      .onErrorResume(error -> {
        log.warn("Client stream error. tenantId={}, topic={}, reason={}",
          headerResponse.requesterId(), topic, error.getMessage());

        return Flux.empty();
      });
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

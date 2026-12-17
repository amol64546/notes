package com.aidtaas.mobius.event.service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "kafka.consumer", ignoreInvalidFields = true)
public class KafkaProperties {

  private String bootstrapServers;
  private String groupId;
  private String constructTopic;
  private String dataTopic;
  private String clientId;
  private String autoOffsetReset = "latest";
  private boolean enableAutoCommit = true;
  private int maxPollRecords = 1000;
  private int maxPollIntervalMs = 300000; // 5 minutes
  private int sessionTimeoutMs = 10000; // 10 seconds

}

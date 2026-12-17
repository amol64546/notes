package com.aidtaas.mobius.event.service.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "event.property", ignoreInvalidFields = true)
public class Properties {

  private String swaggerUrl;
  private String createNodeRelationUrl;
  private String constructAccessibilityUrl;
  private String deleteBulkNodeRelationUrl;
  private String deleteBulkNodeToNodeRelationUrl;


}

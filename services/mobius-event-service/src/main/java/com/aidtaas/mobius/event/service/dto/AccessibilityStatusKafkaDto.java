package com.aidtaas.mobius.event.service.dto;

import com.aidtaas.mobius.event.service.enums.AccessibilityStatus;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class AccessibilityStatusKafkaDto implements Serializable {

  private static final long serialVersionUID = 1L;

  private AccessibilityStatus status;
  private String nodeType;
  private String nodeId;
  private Integer version;
  private String accessType;
  private String universeId;
  private String platformId;
  private String appId;
  private String requesterType;
  private String requesterId;
  private String respondedBy;

  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}

package com.aidtaas.mobius.event.service.entity;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.io.Serializable;
import lombok.Data;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class TokenBody implements Serializable {

  private static final long serialVersionUID = 423095139176931104L;

  private String tenantId;
  private String tenantUserId;
  private String requesterType;
  private String consumerId;
  private String tenantAgentId;
  private String tenantAgentUserId;
  private String email;
  private String name;
  private String platformId;
  private String parentTenantId;

  @Override
  public String toString() {
    return ToStringBuilder.reflectionToString(this, ToStringStyle.JSON_STYLE);
  }
}

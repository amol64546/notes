package com.aidtaas.mobius.event.service.entity;

import java.io.Serializable;
import org.springframework.stereotype.Component;
import lombok.Getter;
import lombok.Setter;

@Component
@Getter
@Setter
public class HeadersHolder implements Serializable {

  private static final long serialVersionUID = 1L;
  private String requestId;
  private String traceId;
  private String spanId;
  private String tenantId;
  private String tenantUserId;
  private String consumerId;
  private String email;
  private String authorization;
  private String name;
  private String requesterType;
  private String platformId;
  private String parentTenantId;
  private String appId;
  private String actionLogUserId;
  private String tenantAgentId;
  private String tenantAgentUserId;
}

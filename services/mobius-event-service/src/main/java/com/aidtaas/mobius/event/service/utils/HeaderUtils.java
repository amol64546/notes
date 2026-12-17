package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.entity.TokenBody;
import com.aidtaas.mobius.event.service.enums.RequesterType;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import jakarta.annotation.PostConstruct;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

@Component
public class HeaderUtils {

  TokenBody tokenBody;

  private final Map<RequesterType, Function<ServerWebExchange, String>> requesterExtractorMap =
      new EnumMap(RequesterType.class);

  @PostConstruct
  public void init() {
    requesterExtractorMap.put(RequesterType.TENANT_USER, exchange -> tokenBody.getTenantUserId());
    requesterExtractorMap.put(RequesterType.TENANT, exchange -> tokenBody.getTenantId());
    requesterExtractorMap.put(RequesterType.AGENT_TENANT, exchange -> tokenBody.getTenantAgentId());
    requesterExtractorMap.put(RequesterType.AGENT_USER,
        exchange -> tokenBody.getTenantAgentUserId());
    requesterExtractorMap.put(RequesterType.CONSUMER, exchange -> tokenBody.getConsumerId());
  }

  /**
   * Utility method to create a HeaderResponse object from a JSON string.
   *
   * @param exchange the ServerWebExchange containing the request attributes
   * @return a HeaderResponse object
   */
  public HeaderResponse createHeaderResponse(ServerWebExchange exchange) {
    tokenBody = (TokenBody) exchange.getAttributes().get("jwtPayload");

    RequesterType requesterType = RequesterType.valueOf(tokenBody.getRequesterType());

    Function<ServerWebExchange, String> requesterIdExtractor = this.requesterExtractorMap.get(
        requesterType);
    String requesterId = requesterIdExtractor.apply(exchange);

    String parentTenantId = this.getTenantId(requesterType.name());
    String requesterName = tokenBody.getName();

    String appId = exchange.getAttribute("appId");
    if (StringUtils.isBlank(appId)) {
      appId = "noAppIdValue";
    }
    String platformId = exchange.getAttribute("platformId");
    if (StringUtils.isBlank(platformId)) {
      platformId = "noPlatformIdValue";
    }

    return HeaderResponse.builder()
        .requesterId(requesterId)
        .requesterType(tokenBody.getRequesterType())
        .appId(appId)
        .platformId(platformId)
        .parentTenantId(parentTenantId)
        .requesterName(requesterName)
        .build();
  }

  public String getTenantId(String requesterType) {
    String tenantId = null;
    if (requesterType.equalsIgnoreCase(RequesterType.TENANT.name())) {
      tenantId = tokenBody.getTenantId();
    } else if (requesterType.equalsIgnoreCase(RequesterType.AGENT_TENANT.name())) {
      tenantId = tokenBody.getTenantAgentId();
    } else if (requesterType.equalsIgnoreCase(RequesterType.TENANT_USER.name())
        || requesterType.equalsIgnoreCase(RequesterType.CONSUMER.name())
        || requesterType.equalsIgnoreCase(RequesterType.AGENT_USER.name())) {
      tenantId = tokenBody.getParentTenantId();
    }
    return tenantId;
  }

}

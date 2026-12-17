package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.config.Properties;
import com.aidtaas.mobius.event.service.entity.NodeVersion;
import com.aidtaas.mobius.event.service.enums.AccessType;
import com.aidtaas.mobius.event.service.enums.NodeType;
import com.aidtaas.mobius.event.service.enums.RequesterType;
import com.aidtaas.mobius.event.service.exceptions.ApiException;
import com.aidtaas.mobius.event.service.exceptions.EventErrors;
import com.aidtaas.mobius.event.service.models.Event;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import jakarta.annotation.PostConstruct;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.function.TriFunction;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccessibilityUtils {

  private final ApiClientUtils apiClientUtils;
  private final Properties properties;

  private final EnumMap<RequesterType, TriFunction<Event, String, AccessType, Boolean>> eventsAccessibility =
      new EnumMap<>(RequesterType.class);

  @PostConstruct
  public void init() {
    eventsAccessibility.put(RequesterType.AGENT_TENANT, this::tenantAccessibilityStatus);
    eventsAccessibility.put(RequesterType.TENANT, this::tenantAccessibilityStatus);
    eventsAccessibility.put(RequesterType.TENANT_USER,
        this::tenantUserAccessibilityStatus);
    eventsAccessibility.put(RequesterType.CONSUMER, this::tenantUserAccessibilityStatus);
    eventsAccessibility.put(RequesterType.AGENT_USER,
        this::tenantUserAccessibilityStatus);
  }

  public Boolean tenantAccessibilityStatus(Event event, String tenantId,
      AccessType accessType) {
    log.info("----CommonMethods class : tenantTemplateAccessibilityStatus methods ----");
    return switch (accessType) {
      case READ -> event.getTenantsWithReadAccess().contains(tenantId);
      case WRITE -> event.getTenantsWithWriteAccess().contains(tenantId);
      case EXECUTE -> event.getTenantsWithExecuteAccess().contains(tenantId);
      default -> false;
    };
  }


  public Boolean tenantUserAccessibilityStatus(Event event, String tenantUserId,
      AccessType accessType) {
    log.info("----CommonMethods class : tenantUserTemplateAccessibilityStatus methods ----");
    return switch (accessType) {
      case READ -> event.getTenantUsersWithReadAccess().contains(tenantUserId);
      case WRITE -> event.getTenantUsersWithWriteAccess().contains(tenantUserId);
      case EXECUTE -> event.getTenantUsersWithExecuteAccess().contains(tenantUserId);
      default -> false;
    };
  }


  public Mono<Void> isTenantOwner(Event event, HeaderResponse headerResponse) {
    log.info("------isTenantOwner Method------");

    return Mono.defer(() -> {
      if (event.getTenantId().equalsIgnoreCase(headerResponse.requesterId())) {
        log.info("------Tenant is owner of the event------");
        return Mono.empty();
      }
      log.warn("------Tenant is not owner of the event------");
      return Mono.error(new ApiException(EventErrors.ACCESS_VIOLATION));
    });
  }

  public Mono<Void> eventAccessibility(Event event,
      HeaderResponse headerResponse, AccessType accessType) {
    return Mono.defer(() -> {
      log.info("------Event Accessibility Method------");

      if (event.getTenantId().equalsIgnoreCase(headerResponse.requesterId())) {
        log.info("------Tenant is owner of the event------");
        return Mono.empty();
      }
      if (Boolean.TRUE.equals(
          eventsAccessibility.get(RequesterType.valueOf(headerResponse.requesterType()))
              .apply(event, headerResponse.requesterId(), accessType))) {
        log.info("------Tenant is authorized to access the event------");
        return Mono.empty();
      }
      log.warn("------Tenant is not authorized to access the event------");
      return Mono.error(new ApiException(EventErrors.TENANT_NOT_AUTHORIZED));
    });
  }

  public Mono<Void> nodeAccessibility(Event event) {
    log.info("------Node Accessibility Method------");
    ConcurrentHashMap<NodeType, List<NodeVersion>> nodeTypeGroupAndAq = new ConcurrentHashMap<>();

    ConcurrentHashMap<AccessType, ConcurrentHashMap<NodeType, List<NodeVersion>>> constructs =
        new ConcurrentHashMap<>();
    nodeTypeGroupAndAq.put(event.getNodeType(),
        List.of(NodeVersion.builder()
            .nodeId(event.getNodeId())
            .version(event.getNodeVersion())
            .build()));
    constructs.put(AccessType.EXECUTE, nodeTypeGroupAndAq);

    log.info("------Node Accessibility Method constructs: {}", constructs);

    // check accessibility via api call
    return apiClientUtils.makeApiCall(HttpMethod.POST, properties.getConstructAccessibilityUrl(),
            Map.of("constructs", constructs))
        .then();
  }
}

package com.aidtaas.mobius.event.service.service;

import com.aidtaas.mobius.event.service.enums.AccessType;
import com.aidtaas.mobius.event.service.enums.RequesterType;
import com.aidtaas.mobius.event.service.models.Event;
import jakarta.annotation.PostConstruct;
import java.util.EnumMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.logging.log4j.util.TriConsumer;
import org.springframework.stereotype.Service;

@RequiredArgsConstructor
@Slf4j
@Service
public class AccessibilityService {

  public final EnumMap<RequesterType, TriConsumer<Event, String, AccessType>> updateEventAccessibility =
      new EnumMap<>(RequesterType.class);

  public final EnumMap<RequesterType, TriConsumer<Event, String, AccessType>> removeEventAccessibility =
      new EnumMap<>(RequesterType.class);

  @PostConstruct
  public void init() {
    updateEventAccessibility.put(RequesterType.TENANT,
        this::updateTenantAccessibilityMetaData);
    updateEventAccessibility.put(RequesterType.AGENT_TENANT,
        this::updateTenantAccessibilityMetaData);
    updateEventAccessibility.put(RequesterType.TENANT_USER,
        this::updateTenantUserAccessibilityMetaData);
    updateEventAccessibility.put(RequesterType.CONSUMER,
        this::updateTenantUserAccessibilityMetaData);
    updateEventAccessibility.put(RequesterType.AGENT_USER,
        this::updateTenantUserAccessibilityMetaData);

    removeEventAccessibility.put(RequesterType.TENANT,
        this::removeTenantAccessibilityMetaData);
    removeEventAccessibility.put(RequesterType.AGENT_TENANT,
        this::removeTenantAccessibilityMetaData);
    removeEventAccessibility.put(RequesterType.TENANT_USER,
        this::removeTenantUserAccessibilityMetaData);
    removeEventAccessibility.put(RequesterType.CONSUMER,
        this::removeTenantUserAccessibilityMetaData);
    removeEventAccessibility.put(RequesterType.AGENT_USER,
        this::removeTenantUserAccessibilityMetaData);
  }

  public void updateTenantAccessibilityMetaData(Event event, String tenantId,
      AccessType accessType) {
    log.info("-----CommonMethods class : tenantTemplateAccessibilityMetaData method-----");

    if (accessType.name().equalsIgnoreCase(AccessType.READ.name())) {
      event.getTenantsWithReadAccess().add(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.WRITE.name())) {
      event.getTenantsWithWriteAccess().add(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.EXECUTE.name())) {
      event.getTenantsWithExecuteAccess().add(tenantId);
    }
  }

  public void updateTenantUserAccessibilityMetaData(Event event, String tenantId,
      AccessType accessType) {
    log.info("-----CommonMethods class : tenantUserTemplateAccessibilityMetaData method-----");
    if (accessType.name().equalsIgnoreCase(AccessType.READ.name())) {
      event.getTenantUsersWithReadAccess().add(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.WRITE.name())) {
      event.getTenantUsersWithWriteAccess().add(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.EXECUTE.name())) {
      event.getTenantUsersWithExecuteAccess().add(tenantId);
    }
  }

  public void removeTenantAccessibilityMetaData(Event event, String tenantId,
      AccessType accessType) {
    log.info("-----CommonMethods class : tenantTemplateAccessibilityMetaData method-----");

    if (accessType.name().equalsIgnoreCase(AccessType.READ.name())) {
      event.getTenantsWithReadAccess().remove(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.WRITE.name())) {
      event.getTenantsWithWriteAccess().remove(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.EXECUTE.name())) {
      event.getTenantsWithExecuteAccess().remove(tenantId);
    }
  }

  public void removeTenantUserAccessibilityMetaData(Event event, String tenantId,
      AccessType accessType) {
    log.info("-----CommonMethods class : tenantUserTemplateAccessibilityMetaData method-----");
    if (accessType.name().equalsIgnoreCase(AccessType.READ.name())) {
      event.getTenantUsersWithReadAccess().remove(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.WRITE.name())) {
      event.getTenantUsersWithWriteAccess().remove(tenantId);
    } else if (accessType.name().equalsIgnoreCase(AccessType.EXECUTE.name())) {
      event.getTenantUsersWithExecuteAccess().remove(tenantId);
    }
  }
}

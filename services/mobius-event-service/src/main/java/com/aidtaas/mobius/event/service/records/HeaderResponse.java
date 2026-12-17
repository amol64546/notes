package com.aidtaas.mobius.event.service.records;

import lombok.Builder;

@Builder
public record HeaderResponse(
    String requesterId,
    String requesterType,
    String requesterName,
    String appId,
    String platformId,
    String parentTenantId) {

}
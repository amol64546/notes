package com.aidtaas.mobius.event.service.utils;

import com.aidtaas.mobius.event.service.dto.Pageable;
import com.aidtaas.mobius.event.service.enums.RequesterType;
import com.aidtaas.mobius.event.service.records.HeaderResponse;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.lang3.ObjectUtils;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;

public class EventUtils {

  // Separate method to handle access control logic
  public static void applyAccessControlFilters(Query query, HeaderResponse headerResponse) {
    String requesterId = headerResponse.requesterId();
    String requesterType = headerResponse.requesterType();

    // Create criteria for read access based on requester type
    Criteria accessCriteria;

    if (RequesterType.TENANT.name().equalsIgnoreCase(requesterType) ||
        RequesterType.AGENT_TENANT.name().equalsIgnoreCase(requesterType)) {
      // If requester is a tenant or agent_tenant, check in tenantsWithReadAccess
      accessCriteria = Criteria.where("tenantsWithReadAccess").in(requesterId);
    } else {
      // If requester is a user, check in tenantUsersWithReadAccess
      accessCriteria = Criteria.where("tenantUsersWithReadAccess").in(requesterId);
    }

    query.addCriteria(accessCriteria);
  }


  public static org.springframework.data.domain.Pageable getPageable(Pageable pageable) {
    // Create Sort object
    Sort.Direction direction = "DESC".equalsIgnoreCase(pageable.getDirection().name())
        ? Sort.Direction.DESC
        : Sort.Direction.ASC;
    Sort sort = Sort.by(direction, pageable.getSort() != null ? pageable.getSort() : "updatedAt");

    // Create Pageable
    return PageRequest.of(pageable.getPage(), pageable.getSize(), sort);
  }

  public static MultiValueMap<String, String> filterSanitized(
      MultiValueMap<String, String> filters) {
    filters = new LinkedMultiValueMap<>(filters);
    filters.remove("page");
    filters.remove("size");
    filters.remove("sort");
    filters.remove("direction");
    filters.remove("ownedOnly");
    filters.remove("fields");
    return filters;
  }

  public static void applyFilters(MultiValueMap<String, String> filters, Query query) {
    if (ObjectUtils.isNotEmpty(filters)) {
      filters.forEach((key, values) -> {
        if (ObjectUtils.isNotEmpty(values)) {
          List<String> expandedValues = values.stream()
              .flatMap(val -> Arrays.stream(val.split(","))) // split on commas
              .map(String::trim)
              .filter(StringUtils::hasText)
              .toList();

          if (!expandedValues.isEmpty()) {
            if (expandedValues.size() == 1) {
              query.addCriteria(Criteria.where(key).is(expandedValues.getFirst()));
            } else {
              query.addCriteria(Criteria.where(key).in(expandedValues));
            }
          }
        }
      });
    }
  }

}

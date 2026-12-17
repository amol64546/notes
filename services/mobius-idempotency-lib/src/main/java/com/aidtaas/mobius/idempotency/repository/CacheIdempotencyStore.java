/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.repository;

import com.aidtaas.mobius.error.services.exception.ApiException;
import com.aidtaas.mobius.idempotency.constant.IdempotencyConstant;
import com.aidtaas.mobius.idempotency.error.IdempotencyError;
import com.aidtaas.mobius.idempotency.records.IdempotencyRecord;
import com.aidtaas.mobius.idempotency.records.Result;
import com.aidtaas.mobius.idempotency.records.Scope;
import java.util.Objects;
import java.util.function.Supplier;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;

/** {@link IdempotencyStore} backed by a Spring {@link CacheManager} cache. */
@Slf4j
public class CacheIdempotencyStore implements IdempotencyStore {

  private final CacheManager cacheManager;

  /**
   * Creates a store backed by the supplied cache manager.
   *
   * @param cacheManager manager providing the idempotency cache
   */
  public CacheIdempotencyStore(CacheManager cacheManager) {
    this.cacheManager = cacheManager;
  }

  @Override
  public Result execute(
      String tenantId,
      String idempotencyKey,
      String fingerprint,
      Supplier<IdempotencyRecord> action) {
    Scope scope = new Scope(tenantId, idempotencyKey);

    Cache cache = getCache();

    IdempotencyRecord existing = cache.get(scope, IdempotencyRecord.class);

    if (existing != null) {
      validateFingerprint(existing, fingerprint);

      log.warn(
          "Duplicate request — returning cached response for tenant: {} key: {}",
          tenantId,
          idempotencyKey);

      return new Result(existing, true);
    }

    log.info("CACHE MISS: tenant: {} idempotency key: {}", tenantId, idempotencyKey);

    IdempotencyRecord produced = action.get();

    if (produced != null) {
      cache.put(scope, produced);

      log.info("CACHE PUT: tenant: {} idempotency key: {}", tenantId, idempotencyKey);
    }

    return new Result(produced, false);
  }

  private Cache getCache() {
    Cache cache = cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE);

    if (cache == null) {
      throw new IllegalStateException("Cache not found: " + IdempotencyConstant.IDEMPOTENCY_CACHE);
    }

    return cache;
  }

  private void validateFingerprint(IdempotencyRecord existing, String fingerprint) {
    if (!Objects.equals(existing.getFingerprint(), fingerprint)) {
      throw new ApiException(
          IdempotencyError.IDEMPOTENCY_KEY_CONFLICT,
          "The Idempotency-Key was already used with a different request.");
    }
  }
}

/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.repository;

import com.aidtaas.mobius.idempotency.records.IdempotencyRecord;
import com.aidtaas.mobius.idempotency.records.Result;
import java.util.function.Supplier;

/** Stores and replays responses keyed by tenant and idempotency key. */
public interface IdempotencyStore {

  /**
   * Atomically resolves the record for the given key, scoped to the tenant.
   *
   * @param tenantId tenant the key belongs to; isolates keys across tenants
   * @param idempotencyKey caller-supplied idempotency key
   * @param fingerprint stable hash of the request payload, used to detect conflicts
   * @param action produces the record to store on a cache miss; may return {@code null} to indicate
   *     the response should not be cached
   * @return the resolved record and whether it was served from a stored entry
   */
  Result execute(
      String tenantId,
      String idempotencyKey,
      String fingerprint,
      Supplier<IdempotencyRecord> action);
}

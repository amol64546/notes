/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.constant;

/** Cache and HTTP header names used by the idempotency support. */
public final class IdempotencyConstant {

  private IdempotencyConstant() {}

  public static final String IDEMPOTENCY_CACHE = "idempotencyCache";

  public static final String TENANT_HEADER = "tenantId";
  public static final String TENANT_HEADER_ALIAS = "X-Tenant-Id";
  public static final String TENANT_USER_HEADER = "tenantUserId";

  public static final String IDEMPOTENCY_HEADER = "X-Idempotency-Key";
  public static final String IDEMPOTENCY_HEADER_ALIAS = "Idempotency-Key";
  public static final String IDEMPOTENCY_HEADER_LEGACY = "X-Idempotent-Key";
  public static final String REPLAYED_HEADER = "X-Idempotency-Replayed";
  public static final String PROCESSED_AT_HEADER = "X-Idempotency-Processed-At";
}

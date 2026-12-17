/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.records;

/** Cache key that scopes an idempotency key to a single tenant. */
public record Scope(String tenantId, String idempotencyKey) {}

/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.records;

/** Outcome of an idempotency lookup: the stored record and whether it was replayed. */
public record Result(IdempotencyRecord record, boolean replayed) {}

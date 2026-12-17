/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.error;

/** Wraps a checked failure thrown while proceeding with the intercepted invocation. */
public class ProceedFailure extends RuntimeException {
  /**
   * Creates a failure wrapping the original cause.
   *
   * @param cause the throwable raised by the intercepted invocation
   */
  public ProceedFailure(Throwable cause) {
    super(cause);
  }
}

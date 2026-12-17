/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.error;

import com.aidtaas.mobius.error.services.error.CommonErrors;
import com.aidtaas.mobius.error.services.error.Error;
import com.aidtaas.mobius.error.services.error.ErrorMessage;
import org.springframework.http.HttpStatus;

/** Error catalogue for idempotency handling. */
public class IdempotencyError extends CommonErrors {

  public static final Error MISSING_IDEMPOTENCY_KEY =
      new Error(
          HttpStatus.BAD_REQUEST,
          400030,
          "Missing idempotency key in request header.",
          "Please include the idempotency key in the request header to ensure safe retries.",
          ErrorMessage.builder()
              .rootMessage(
                  "The idempotency key is required for this request but was not found in the"
                      + " request header. Please ensure that you include the idempotency key in"
                      + " your request header and try again.")
              .build());

  public static final Error MISSING_TENANT_ID =
      new Error(
          HttpStatus.BAD_REQUEST,
          400031,
          "Missing tenant id in request header.",
          "Please include the tenant id in the request header.",
          ErrorMessage.builder()
              .rootMessage(
                  "The tenant id is required to scope the idempotency key but was not found in"
                      + " the request header. Please ensure that you include the tenant id in your"
                      + " request header and try again.")
              .build());

  public static final Error IDEMPOTENCY_KEY_CONFLICT =
      new Error(
          HttpStatus.CONFLICT,
          409030,
          "Idempotency key reused with a different request.",
          "Use a new idempotency key for a different request payload.",
          ErrorMessage.builder()
              .rootMessage(
                  "The Idempotency-Key was already used with a different request. Reusing an"
                      + " idempotency key is only allowed when the request payload is identical."
                      + " Please retry with the original payload or use a new idempotency key.")
              .build());
}

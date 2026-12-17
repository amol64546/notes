/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.records;

import java.io.Serializable;
import java.util.Date;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Response snapshot stored against an idempotency key so a retry can replay it. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IdempotencyRecord implements Serializable {

  private static final long serialVersionUID = 1L;

  private String idempotencyKey;
  private String fingerprint;
  private String responseBody;
  private int responseStatus;
  private Date processedAt;
}

/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.config;

import com.aidtaas.mobius.idempotency.aspect.IdempotencyAspect;
import com.aidtaas.mobius.idempotency.repository.CacheIdempotencyStore;
import com.aidtaas.mobius.idempotency.repository.IdempotencyStore;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;

/** Auto-configuration wiring the idempotency store and aspect. */
@Configuration
@ConditionalOnProperty(name = "mobius.idempotency.enabled", havingValue = "true")
@EnableCaching
public class IdempotencyAutoConfig {

  /**
   * Creates the cache-backed idempotency store.
   *
   * @param cacheManager manager providing the idempotency cache
   * @return the idempotency store
   */
  @Bean
  @Order(1)
  public IdempotencyStore idempotencyCache(CacheManager cacheManager) {
    return new CacheIdempotencyStore(cacheManager);
  }

  /**
   * Creates the aspect that intercepts annotated methods.
   *
   * @param cacheIdempotencyStore store used to record and replay responses
   * @param objectMapper mapper used to serialise responses and fingerprint payloads
   * @param httpServletRequest current request, read for the idempotency and tenant headers
   * @return the idempotency aspect
   */
  @Bean
  @Order(2)
  @ConditionalOnBean(IdempotencyStore.class)
  public IdempotencyAspect idempotencyAspect(
      IdempotencyStore cacheIdempotencyStore,
      ObjectMapper objectMapper,
      HttpServletRequest httpServletRequest) {
    return new IdempotencyAspect(cacheIdempotencyStore, objectMapper, httpServletRequest);
  }
}

/*
 * Copyright (c) 2026 Mobius DTaaS (aidtaas). All rights reserved.
 *
 * This file is proprietary and confidential. Unauthorized copying,
 * distribution, or use of this file, via any medium, is strictly prohibited.
 */

package com.aidtaas.mobius.idempotency.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.aidtaas.mobius.error.services.exception.ApiException;
import com.aidtaas.mobius.idempotency.constant.IdempotencyConstant;
import com.aidtaas.mobius.idempotency.records.IdempotencyRecord;
import com.aidtaas.mobius.idempotency.records.Result;
import com.aidtaas.mobius.idempotency.records.Scope;
import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.http.HttpStatus;

/**
 * Behavioural tests for {@link CacheIdempotencyStore}. Exercises cache miss / replay,
 * fingerprint-conflict detection, the "null result is not cached" contract, tenant scoping and the
 * missing-cache failure mode. The Spring {@link CacheManager}/{@link Cache} pair is mocked so no
 * real cache infrastructure is required.
 */
@ExtendWith(MockitoExtension.class)
class CacheIdempotencyStoreTest {

  @Mock private CacheManager cacheManager;

  @Mock private Cache cache;

  private CacheIdempotencyStore store;

  @BeforeEach
  void setUp() {
    store = new CacheIdempotencyStore(cacheManager);
  }

  private static IdempotencyRecord record(String key, String fingerprint, int status) {
    return IdempotencyRecord.builder()
        .idempotencyKey(key)
        .fingerprint(fingerprint)
        .responseBody("{\"ok\":true}")
        .responseStatus(status)
        .processedAt(new Date())
        .build();
  }

  @Test
  void cacheMissRunsActionOncePutsRecordAndReturnsNonReplayed() {
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(cache);
    when(cache.get(any(Scope.class), eq(IdempotencyRecord.class))).thenReturn(null);

    AtomicInteger calls = new AtomicInteger();
    IdempotencyRecord produced = record("key-1", "fp-1", HttpStatus.OK.value());

    Result result =
        store.execute(
            "tenant-1",
            "key-1",
            "fp-1",
            () -> {
              calls.incrementAndGet();
              return produced;
            });

    assertThat(calls.get()).isEqualTo(1);
    assertThat(result.replayed()).isFalse();
    assertThat(result.record()).isSameAs(produced);
    verify(cache).put(new Scope("tenant-1", "key-1"), produced);
  }

  @Test
  void cacheMissWithNullProducedDoesNotPutAndReturnsNullRecord() {
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(cache);
    when(cache.get(any(Scope.class), eq(IdempotencyRecord.class))).thenReturn(null);

    Result result = store.execute("tenant-1", "key-1", "fp-1", () -> null);

    assertThat(result.replayed()).isFalse();
    assertThat(result.record()).isNull();
    verify(cache, never()).put(any(), any());
  }

  @Test
  void cacheHitWithMatchingFingerprintReplaysStoredRecordWithoutRunningAction() {
    IdempotencyRecord existing = record("key-1", "fp-1", 201);
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(cache);
    when(cache.get(any(Scope.class), eq(IdempotencyRecord.class))).thenReturn(existing);

    AtomicInteger calls = new AtomicInteger();
    Result result =
        store.execute(
            "tenant-1",
            "key-1",
            "fp-1",
            () -> {
              calls.incrementAndGet();
              return record("key-1", "fp-1", 200);
            });

    assertThat(calls.get()).isZero();
    assertThat(result.replayed()).isTrue();
    assertThat(result.record()).isSameAs(existing);
    verify(cache, never()).put(any(), any());
  }

  @Test
  void cacheHitWithDifferentFingerprintThrowsConflict() {
    IdempotencyRecord existing = record("key-1", "fp-original", 200);
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(cache);
    when(cache.get(any(Scope.class), eq(IdempotencyRecord.class))).thenReturn(existing);

    assertThatThrownBy(
            () ->
                store.execute(
                    "tenant-1",
                    "key-1",
                    "fp-different",
                    () -> record("key-1", "fp-different", 200)))
        .isInstanceOf(ApiException.class)
        .satisfies(
            ex ->
                assertThat(((ApiException) ex).getHttpStatusCode()).isEqualTo(HttpStatus.CONFLICT));

    verify(cache, never()).put(any(), any());
  }

  @Test
  void missingCacheThrowsIllegalState() {
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(null);

    assertThatThrownBy(
            () -> store.execute("tenant-1", "key-1", "fp-1", () -> record("key-1", "fp-1", 200)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining(IdempotencyConstant.IDEMPOTENCY_CACHE);
  }

  @Test
  void differentTenantsResolveToDistinctScopes() {
    when(cacheManager.getCache(IdempotencyConstant.IDEMPOTENCY_CACHE)).thenReturn(cache);
    when(cache.get(any(Scope.class), eq(IdempotencyRecord.class))).thenReturn(null);

    IdempotencyRecord recA = record("key", "fp", 200);
    IdempotencyRecord recB = record("key", "fp", 200);

    store.execute("tenant-A", "key", "fp", () -> recA);
    store.execute("tenant-B", "key", "fp", () -> recB);

    verify(cache).put(new Scope("tenant-A", "key"), recA);
    verify(cache).put(new Scope("tenant-B", "key"), recB);
  }
}

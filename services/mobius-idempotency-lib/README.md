# Idempotency System Documentation

## 🎯 What is Idempotency?

**Simple definition:** If you do the same action multiple times, you get the same result. This prevents duplicate processing when requests are retried.

---



## Mobius Idempotency Lib Integration

This section explains how to integrate `mobius-idempotency-lib` into a Spring Boot service.

### 1. Add Maven Dependency

Add the following dependency in your `pom.xml`:

```xml
<dependency>
    <groupId>com.aidtaas.mobius</groupId>
    <artifactId>mobius-idempotency-lib</artifactId>
    <version>0.0.9</version>
</dependency>
```

### 2. Enable Component Scanning

Add the following package paths in your Spring Boot application class or configuration class:

```java
@ComponentScan(
    basePackages = {
        "com.aidtaas.mobius.idempotency",
        "com.aidtaas.mobius.cache.wrapper.lib.config"
    }
)
```

Example:

```java
@SpringBootApplication
@ComponentScan(
    basePackages = {
        "com.yourcompany.yourservice",
        "com.aidtaas.mobius.idempotency",
        "com.aidtaas.mobius.cache.wrapper.lib.config"
    }
)
public class YourServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(YourServiceApplication.class, args);
    }
}
```

### 3. Add Required Properties

Add the following properties in `application.properties`:

```properties
mobius.idempotency.enabled=true
mobius.cache.ttls.idempotencyCache=1h
```

Or, if using `application.yml`:

```yaml
mobius:
  idempotency:
    enabled: true
  cache:
    ttls:
      idempotencyCache: 1h
```

### 4. Use `@Idempotency` or `@GlobalIdempotency` Annotation

Apply the `@Idempotency` or `@GlobalIdempotency` annotation on controller implementation methods where the response type is `ResponseEntity<?>`.

- `@Idempotency`: Standard idempotency, which requires both the idempotency key and a `tenantId` header.
- `@GlobalIdempotency`: Global idempotency, which bypasses the `tenantId` requirement and relies solely on the idempotency key.

Example:

```java
@Idempotency
@Override
public ResponseEntity<?> createResource(CreateResourceRequest request) {
    // business logic
    return ResponseEntity.ok(response);
}

@GlobalIdempotency
@Override
public ResponseEntity<?> createGlobalResource(CreateResourceRequest request) {
    // business logic
    return ResponseEntity.ok(response);
}
```

> Note: These annotations should be used on controller implementation methods where the API response is wrapped with `ResponseEntity<>`.

### 5. Request Header

Clients must send the following request header while calling idempotency APIs:

```http
X-Idempotency-Key: <unique-idempotency-key>
```

Example:

```http
POST /api/v1/resources
X-Idempotency-Key: 123e4567-e89b-12d3-a456-426614174000
Content-Type: application/json
```

### 6. Response Headers

The API response will include the following headers:

| Header                       | Description                                            |
| ---------------------------- | ------------------------------------------------------ |
| `X-Idempotency-Key`           | The idempotency key received in the request            |
| `X-Idempotency-Replayed`     | Indicates whether the response was replayed from cache |
| `X-Idempotency-Processed-At` | Timestamp when the request was processed               |

Example response headers:

```http
X-Idempotency-Key: 123e4567-e89b-12d3-a456-426614174000
X-Idempotency-Replayed: false
X-Idempotency-Processed-At: 2026-06-25T10:30:00Z
```

### 7. Summary

To enable idempotency for an API:

1. Add the `mobius-idempotency-lib` dependency.
2. Add the required component scan packages.
3. Enable idempotency using application properties.
4. Add `@Idempotency` or `@GlobalIdempotency` on eligible controller implementation methods.
5. Pass `X-Idempotency-Key` (and `tenantId` if using `@Idempotency`) in the request header.
6. Verify idempotency-related response headers.


## 📊 The Complete Flow

```
Request comes in
    ↓
Check for X-Idempotency-Key header
    ↓
    ├─→ Key found before? → Return cached result (REPLAY)
    │
    └─→ Key NOT found? → Execute business logic → Cache result → Return (FIRST TIME)
```

---

## 🔄 Case 1: First Request (NEW)

### Scenario: Transferring $100 from Account A to Account B

**Request 1:**
```
Headers:
  X-Idempotency-Key: "transfer-123"
  tenantId: "company-xyz"

Body:
  from: "AccountA"
  to: "AccountB"
  amount: 100
```

### What happens:

1. ✅ Aspect receives the request
2. ✅ Checks cache with key `("company-xyz", "transfer-123")`
3. ❌ **Not found in cache** → Cache miss
4. ✅ Executes the actual transfer logic
5. ✅ **Saves the response** in cache (with fingerprint of request)
6. ✅ Returns response with `Idempotency-Replayed: false`

### Response (First Time):
```json
{
  "status": 200,
  "body": {
    "transactionId": "txn-999",
    "message": "Transfer successful"
  },
  "header": "Idempotency-Replayed: false"
}
```

### What's cached:
```
Scope: ("company-xyz", "transfer-123")
  ↓
IdempotencyRecord:
  - fingerprint: "abc123xyz" (SHA-256 of request body)
  - responseBody: "{...transfer successful...}"
  - responseStatus: 200
  - processedAt: 2024-01-15 10:30:00
```

---

## 🔁 Case 2: Duplicate Request (REPLAY)

### Scenario: Same transfer request sent again (network retry)

**Request 2 (Same idempotency key):**
```
Headers:
  X-Idempotency-Key: "transfer-123"  ← SAME KEY
  tenantId: "company-xyz"

Body:
  from: "AccountA"
  to: "AccountB"
  amount: 100
```

### What happens:

1. ✅ Aspect receives the request
2. ✅ Checks cache with key `("company-xyz", "transfer-123")`
3. ✅ **Found in cache!**
4. ✅ Validates fingerprint matches (same request body)
5. ❌ **Does NOT execute** the transfer again
6. ✅ Returns **cached response** with `Idempotency-Replayed: true`

### Response (Replayed):
```json
{
  "status": 200,
  "body": {
    "transactionId": "txn-999",
    "message": "Transfer successful"
  },
  "header": "Idempotency-Replayed: true"
}
```

**Result:** ✅ Same response, no duplicate transfer!

---

## ⚠️ Case 3: Conflict (SAME KEY, DIFFERENT REQUEST)

### Scenario: User reuses same idempotency key with different amount

**Request 3:**
```
Headers:
  X-Idempotency-Key: "transfer-123"  ← SAME KEY
  tenantId: "company-xyz"

Body:
  from: "AccountA"
  to: "AccountB"
  amount: 500  ← DIFFERENT AMOUNT
```

### What happens:

1. ✅ Aspect receives the request
2. ✅ Checks cache
3. ✅ **Found in cache**
4. ❌ Computes new fingerprint: `"xyz789abc"` (different!)
5. ❌ Compares with cached fingerprint: `"abc123xyz"`
6. 💥 **MISMATCH!** → Throws exception

### Error Response:
```json
{
  "error": "IDEMPOTENCY_KEY_CONFLICT",
  "message": "The Idempotency-Key was already used with a different request."
}
```

**Why this matters:** Prevents accidental misuse of idempotency keys.

---

## ❌ Case 4: Non-Successful Response (NOT CACHED)

### Scenario: Transfer fails due to insufficient funds

**Request 4:**
```
Headers:
  X-Idempotency-Key: "transfer-456"  ← NEW KEY
  tenantId: "company-xyz"

Body:
  from: "AccountA" (balance: $50)
  to: "AccountB"
  amount: 100
```

### What happens:

1. ✅ Aspect receives the request
2. ✅ Cache miss (new key)
3. ✅ Executes the transfer logic
4. ❌ Transfer fails (status: 400 Bad Request)
5. ❌ **Does NOT cache** the failure
6. ✅ Returns the live error response

### Response:
```json
{
  "status": 400,
  "body": {
    "error": "INSUFFICIENT_FUNDS",
    "message": "Account balance too low"
  }
}
```

**Why?** Failures aren't idempotency — the client should retry with potentially different data.

---

## 📋 Summary: Decision Tree

```
Request arrives with X-Idempotency-Key header
    │
    ├─ Key in cache?
    │   │
    │   ├─ YES → Fingerprint matches?
    │   │   │
    │   │   ├─ YES → Return cached (replayed=true) ✅
    │   │   └─ NO → Throw CONFLICT error ❌
    │   │
    │   └─ NO → Execute logic
    │       │
    │       ├─ Success (2xx)? → Cache response, return (replayed=false) ✅
    │       └─ Failure (4xx/5xx)? → Don't cache, return live error ❌
```

---

## 🔑 Key Components

| Component | Role |
|-----------|------|
| **Aspect** | Intercepts requests, manages the flow |
| **Store** | Manages the cache (reads/writes) |
| **Record** | Holds: response body, status, fingerprint, timestamp |
| **Scope** | Cache key = (tenantId + idempotencyKey) |
| **Result** | Returns: record + replay flag |

---

## 💡 Real-World Benefits

| Scenario | Benefit |
|----------|---------|
| Network timeout | Client retries → Gets same response automatically |
| Mobile app hiccup | User taps button twice → Only charged once |
| Load balancer retry | Distributed request → Still idempotency across servers |
| Webhook retries | Payment processor retries → Same result guaranteed |

---

## 📝 Request/Response Headers

### Request Headers (Required)
```
X-Idempotency-Key: "transfer-123"    ← Unique key for the request
tenantId: "company-xyz"              ← Tenant identifier
```

### Response Headers (Returned)
```
Idempotency-Key: "transfer-123"              ← Echo of request key
Idempotency-Replayed: true|false             ← Was this cached?
Idempotency-Processed-At: 2024-01-15T10...Z  ← When first processed
```

---

## 🎯 How Idempotency-Replayed Header is Set

### Path 1: REPLAY REQUEST (Cached Response)

```java
if (result.replayed()) {
  return ResponseEntity
    .status(record.getResponseStatus())
    .header("Idempotency-Key", idempotencyKey)
    .header("Idempotency-Replayed", "true")
    .header("Idempotency-Processed-At", timestamp)
    .body(body);
}
```

**Response Example:**
```
HTTP/1.1 200 OK
Idempotency-Key: transfer-123
Idempotency-Replayed: true
Idempotency-Processed-At: 2024-01-15T10:30:00Z
Content-Type: application/json

{
  "transactionId": "txn-999",
  "message": "Transfer successful"
}
```

---

### Path 2: FIRST SUCCESSFUL EXECUTION (New ResponseEntity)

```java
if (response instanceof ResponseEntity<?> responseEntity) {
  return ResponseEntity
    .status(responseEntity.getStatusCode())
    .headers(responseEntity.getHeaders())
    .header("Idempotency-Key", idempotencyKey)
    .header("Idempotency-Replayed", "false")
    .header("Idempotency-Processed-At", timestamp)
    .body(responseEntity.getBody());
}
```

**Response Example:**
```
HTTP/1.1 200 OK
Idempotency-Key: transfer-123
Idempotency-Replayed: false
Idempotency-Processed-At: 2024-01-15T10:30:00Z
Content-Type: application/json

{
  "transactionId": "txn-999",
  "message": "Transfer successful"
}
```

---

### Path 3: FIRST EXECUTION (Non-ResponseEntity)

```java
return response;  // ← NO HEADER ADDED
```

**Response:** No idempotency headers added (cannot wrap plain POJO).

---

### Path 4: FAILURE/NON-2xx RESPONSE

```java
if (record == null) {
  return liveResponse.get();  // ← NOT CACHED
}
```

**Response Example:**
```
HTTP/1.1 400 Bad Request
Content-Type: application/json

{
  "error": "INSUFFICIENT_FUNDS",
  "message": "Account balance too low"
}
```

**Note:** No idempotency headers (failure not cached).

---

## 📊 Header Summary Table

| Scenario | Cache Hit? | Response Type | Idempotency-Replayed | Notes |
|----------|-----------|--------------|----------------------|-------|
| Replay (2xx) | ✅ YES | ResponseEntity | `true` | Always added for replays |
| First Success | ❌ NO | ResponseEntity | `false` | Only if wrapped in ResponseEntity |
| First Success | ❌ NO | Plain POJO | **None** | Can't add header to plain object |
| First Failure | ❌ NO | Any | **None** | Failures not cached |

---

## 💾 Cache Storage Details

### Where is Cache Stored?

The actual cache storage is **configured in Spring** and handled by the `CacheManager`:

```
IdempotencyStore.execute()
    ↓
cache.put(scope, produced)  ← Line that stores data
    ↓
CacheManager (Spring Framework)
    ↓
Actual Cache Provider
    ├─ Redis (Distributed, persistent)
    ├─ Caffeine (In-Memory, local JVM)
    ├─ Ehcache (Configurable, persistent)
    └─ Other providers
```

### Configuration Examples

**Option 1: Using Redis**
```properties
# application.properties
spring.cache.type=redis
spring.redis.host=localhost
spring.redis.port=6379
```

**Option 2: Using Caffeine (In-Memory)**
```properties
# application.properties
spring.cache.type=caffeine
spring.cache.caffeine.spec=maximumSize=1000,expireAfterWrite=10m
```

**Option 3: Spring Configuration Bean**
```java
@Configuration
@EnableCaching
public class CacheConfig {
  
  @Bean
  public CacheManager cacheManager() {
    return new ConcurrentMapCacheManager("idempotencyCache");
  }
}
```

---

## 🔒 HTTP Header Naming Convention

### Recommended Format (RFC 6648)

```
Idempotency-Key: "transfer-123"        ✅ Correct
Idempotency-Replayed: true             ✅ Correct
Idempotency-Processed-At: timestamp    ✅ Correct
```

### NOT Recommended (Deprecated)

```
X-Idempotency-Key: "transfer-123"      ❌ Outdated (X- prefix deprecated)
X-Idempotency-Replayed: true           ❌ Outdated (X- prefix deprecated)
```

### Why?

- RFC 6648 deprecated the `X-` convention in 2012
- Industry leaders (Stripe, AWS, Google) don't use `X-` for standard headers
- Cleaner, more consistent API design

---

## 🎯 Client Usage Example

### JavaScript/Node.js

```javascript
async function transferMoney(amount, idempotencyKey) {
  const response = await fetch('/api/transfer', {
    method: 'POST',
    headers: {
      'X-Idempotency-Key': idempotencyKey,
      'tenantId': 'company-xyz',
      'Content-Type': 'application/json'
    },
    body: JSON.stringify({ 
      from: 'AccountA', 
      to: 'AccountB', 
      amount 
    })
  });

  const data = await response.json();
  
  // Verify idempotency
  const responseKey = response.headers.get('Idempotency-Key');
  const isReplayed = response.headers.get('Idempotency-Replayed');
  const processedAt = response.headers.get('Idempotency-Processed-At');
  
  console.log({
    key: responseKey,
    replayed: isReplayed === 'true',
    firstProcessed: processedAt,
    transactionId: data.transactionId
  });
  
  return data;
}

// Usage
transferMoney(100, 'txn-12345');
// Output:
// {
//   key: 'txn-12345',
//   replayed: true,
//   firstProcessed: '2024-01-15T10:30:00Z',
//   transactionId: 'txn-999'
// }
```

---

## 🏗️ Architecture Overview

```
┌─────────────────────────────────────┐
│   Client Request                    │
│   + X-Idempotency-Key                │
│   + tenantId                        │
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│   IdempotencyAspect                 │
│   - Intercepts request              │
│   - Validates headers               │
│   - Computes fingerprint            │
└─────────────────────────────────────┘
            ↓
┌─────────────────────────────────────┐
│   IdempotencyStore                  │
│   - Checks cache (hit/miss)         │
│   - Validates fingerprint           │
│   - Manages execution               │
└─────────────────────────────────────┘
            ↓
        ┌───┴───┐
        ↓       ↓
    HIT      MISS
    │         │
    ├─→ Return cached  ├─→ Execute business logic
    │   response       │   
    │   + replayed:    │   ├─→ Success (2xx)?
    │     true         │   │   ├─→ Cache response
    │                  │   │   └─→ Return + replayed: false
    │                  │   │
    │                  │   └─→ Failure (4xx/5xx)?
    │                  │       └─→ Don't cache, return error
    │                  │
    └──────────┬───────┘
               ↓
    ┌─────────────────────────────────────┐
    │   Client Response                   │
    │   + Idempotency-Key                 │
    │   + Idempotency-Replayed            │
    │   + Idempotency-Processed-At        │
    └─────────────────────────────────────┘
```

---

## ✅ Best Practices

### For Implementation

1. **Always use Idempotency-Key** in request headers
2. **Cache only 2xx responses** (not failures)
3. **Validate fingerprints** to detect conflicts
4. **Use appropriate cache TTL** (e.g., 24 hours)
5. **Log all idempotency events** for debugging
6. **Return response headers** for client verification

### For Clients

1. **Generate unique keys** per request
2. **Reuse keys for retries** of the same request
3. **Check Idempotency-Replayed header** to detect replays
4. **Handle conflicts gracefully** (IDEMPOTENCY_KEY_CONFLICT)
5. **Implement exponential backoff** for retries
6. **Store keys for audit trails** (compliance)

---

## 🐛 Troubleshooting

### Issue: IDEMPOTENCY_KEY_CONFLICT

**Cause:** Same key used with different request body

**Solution:**
```java
// Don't do this
POST /api/transfer with key="txn-1" and amount=100
POST /api/transfer with key="txn-1" and amount=500  ← CONFLICT!

// Do this instead
POST /api/transfer with key="txn-1" and amount=100
POST /api/transfer with key="txn-1" and amount=100  ← OK (replay)
```

### Issue: Cache Not Working

**Check:**
1. Is `CacheManager` configured?
2. Is `@EnableCaching` enabled?
3. Is cache provider (Redis/Caffeine) running?
4. Are headers being sent correctly?

### Issue: Headers Not Appearing

**Check:**
1. Is response wrapped in `ResponseEntity`?
2. Are you in a replay scenario (cache hit)?
3. Is response status 2xx (success)?

---

## 📚 References

- [RFC 6648: Deprecating the "X-" Prefix](https://datatracker.ietf.org/doc/html/rfc6648)
- [Stripe Idempotency Documentation](https://stripe.com/docs/api/Idempotency_requests)
- [Spring Cache Documentation](https://spring.io/guides/gs/caching/)
- [REST API Best Practices](https://restfulapi.net/http-status-codes-tutorial/)

---

## 📞 Support

For questions or issues with the idempotency system:
1. Check the troubleshooting section
2. Review logs for idempotency warnings
3. Verify cache configuration
4. Ensure headers are being sent correctly

---

**Last Updated:** June 25, 2024  
**Version:** 1.0

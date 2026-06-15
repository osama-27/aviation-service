# Aviation API Microservice

A production-ready Java + Spring Boot microservice that wraps the [AviationWeather.gov Data API](https://aviationweather.gov/data/api/) to provide airport information by ICAO code.

## Requirements

- Java 17+
- Maven 3.8+
- Docker (optional)

## Quick Start

```bash
# Build
./mvnw clean package

# Run
./mvnw spring-boot:run
```

The service starts on port `8080`.

## Docker

```bash
./mvnw clean package -DskipTests
docker build -t aviation-api .
docker run -p 8080:8080 aviation-api
```

## API Usage

### Get Airport by ICAO

```bash
curl http://localhost:8080/api/v1/airports/KSFO
```

**Response (200):**
```json
{
  "icao": "KSFO",
  "iata": "SFO",
  "name": "SAN FRANCISCO/SAN FRANCISCO INTL",
  "city": "SAN FRANCISCO",
  "state": "CA",
  "country": "US",
  "latitude": 37.6188,
  "longitude": -122.3754,
  "elevationFeet": 4,
  "hasTower": true,
  "runwayCount": 4
}
```

### Error Responses

| Status | Cause |
|--------|-------|
| `400` | Invalid ICAO code (not exactly 4 uppercase letters) |
| `404` | Airport not found (upstream returns 204/no data) |
| `429` | Rate limit exceeded |
| `503` | Service temporarily unavailable (no cached data) |
| `500` | Unexpected internal error |

**Example 404:**
```json
{
  "timestamp": "2024-06-14T10:15:30Z",
  "status": 404,
  "error": "Not Found",
  "message": "Airport not found for ICAO: XXXX"
}
```

## API Documentation

Interactive OpenAPI docs are available at:
- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/api-docs`

## Architecture

```
Controller → Service → Cache Service → Client → AviationWeather.gov API
                ↓                          ↓
      Resilience4j (Retry / CB / RL)    Caffeine Cache
```

- **Controller:** Input validation, MDC tracing, HTTP response mapping, OpenAPI annotations
- **Service:** Orchestration + Resilience4j annotations; stale-cache fallback when circuit is open
- **Cache Service:** Caffeine-backed `@Cacheable` with 24-hour TTL; serves stale data during outages
- **Client:** WebClient integration with 5s timeout and custom User-Agent
- **Exception Handler:** Structured error responses with SLF4J logging
- **Request Logging Filter:** Inbound request/response logging with trace IDs (excludes actuator)
- **Health Indicator:** Probes upstream API readiness via `/actuator/health`
- **@Validated Config:** Application properties validated at startup
- **Cache Warm-up:** Scheduled job at 06:00 daily pre-fetches top 10 busiest airports

### Caching Strategy

| Aspect | Behavior |
|--------|----------|
| **Provider** | Caffeine (in-memory, no external infra) |
| **TTL** | 24 hours (`expireAfterWrite`) |
| **Capacity** | 10,000 entries |
| **Fallback** | When circuit breaker opens, stale cached data is returned instead of 503 |
| **Warm-up** | Cron job pre-fetches KJFK, KLAX, KSFO, EGLL, LFPG, RJTT, OMDB, VHHH, WSSS, SBGR |

### Resilience Configuration

| Pattern | Behavior |
|---------|----------|
| **Retry** | 3 attempts with exponential backoff (1s, 2s, 4s) on timeouts / 5xx errors |
| **Circuit Breaker** | Opens after 5 failures in 10 calls; 30s cooldown; half-open with 3 probes |
| **Rate Limiter** | 60 requests/minute (self-throttling before upstream limits) |
| **Fallback** | Returns stale cached data if available; throws 503 only if no cache entry exists |

### Actuator Endpoints

| Endpoint | Description |
|----------|-------------|
| `/actuator/health` | Application + upstream health |
| `/actuator/circuitbreakers` | Circuit breaker state |
| `/actuator/ratelimiters` | Rate limiter state |
| `/actuator/prometheus` | Prometheus-compatible metrics |
| `/actuator/metrics` | Micrometer metrics catalogue |

## Running Tests

### All tests
```bash
./mvnw test
```

### Unit tests only
```bash
./mvnw test -Dtest="!*IntegrationTest"
```

### Integration tests
```bash
./mvnw test -Dtest="*IntegrationTest"
```

Tests include:
- **Client tests:** Response mapping (200), empty response (204/200→404)
- **Service tests:** Validation, delegation, exception propagation
- **Controller tests:** HTTP status codes, JSON payloads
- **Integration tests:** Full Spring Boot stack with MockWebServer simulating upstream API; cache hit verification (second identical request does not hit upstream)

## Assumptions & Decisions

1. **Single endpoint scope:** Only ICAO lookup is implemented, per assignment.
2. **ICAO format:** Strictly 4 uppercase letters (`^[A-Z]{4}$`).
3. **No authentication:** No user management is required.
4. **No caching:** The fallback strategy is fail-fast (503) rather than stale data. A real production service might add Caffeine/Redis caching on top.
5. **WebClient over RestTemplate:** RestTemplate is deprecated in Spring 6. WebClient is the modern, timeout-friendly replacement.
6. **Resilience4j over Spring Cloud Circuit Breaker:** Lighter weight, no discovery server required.
7. **Spring MVC over WebFlux:** Single-endpoint service; WebFlux adds complexity without clear benefit.
8. **MockWebServer over WireMock:** Lighter dependency, no separate process, integrates cleanly with WebClient.
9. **Dockerfile:** Uses `eclipse-temurin:17-jre-alpine` for a small production image.
10. **Prometheus metrics:** Exposed via `/actuator/prometheus` for monitoring integration.
11. **OpenAPI docs:** SpringDoc provides interactive API documentation at runtime.
12. **@Validated config:** Configuration properties are type-safe and validated at startup via `@Validated` and Hibernate Validator.
13. **Caching:** Caffeine with 24-hour TTL. Airport data is largely static; stale data during outages is preferable to 503.
14. **Cache warm-up:** Scheduled at 06:00 UTC to pre-load hot airports before peak traffic.
# Secure REST API

[![CI](https://github.com/tigerhunyawr-droid/secure-rest-api/actions/workflows/ci.yml/badge.svg)](https://github.com/tigerhunyawr-droid/secure-rest-api/actions/workflows/ci.yml)
[![Java 17](https://img.shields.io/badge/Java-17-blue)](https://adoptium.net/)
[![Spring Boot 3.3](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen)](https://spring.io/projects/spring-boot)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

A **production-ready REST API template** in Spring Boot — the boring parts of a real API, done properly, so you can start from a secure foundation instead of a tutorial toy.

Day 2 of the [30 advanced repos in 30 days](https://github.com/tigerhunyawr-droid) challenge.

## What it does

A complete Tasks API (create, read, update, delete) with everything a production API needs around it:

| Feature | How |
| --- | --- |
| **Pagination** | `page`, `size` (max 100) and `sort` on every list call, with a stable response envelope |
| **Filtering & search** | Filter by status, priority, assignee and due-date range; full-text search over title + description |
| **Validation** | Bean Validation on every input — bad data gets a `400` with per-field messages, never a `500` |
| **API-key auth** | Stateless `X-API-Key` auth, constant-time key comparison, no sessions |
| **Rate limiting** | Token-bucket limiter, per API key (default 100 req/min), `429` + `Retry-After` when exceeded |
| **Error handling** | One error shape everywhere: RFC 7807 Problem Details (`type`, `title`, `status`, `detail`, `instance`) |
| **Request tracing** | Every request gets an `X-Request-Id` (yours, or generated) echoed on the response and in logs |
| **Security headers** | CSP, frame options, referrer policy via Spring Security; stateless, CSRF disabled by design |
| **API docs** | OpenAPI 3 + Swagger UI at `/swagger-ui.html`, with the API-key scheme built in |
| **Observability** | Spring Actuator health/info endpoints |

## Quick start

**Requirements:** Java 17+, Maven 3.9+ (or Docker).

```bash
git clone https://github.com/tigerhunyawr-droid/secure-rest-api.git
cd secure-rest-api
mvn spring-boot:run
```

The API is live at `http://localhost:8080`. Swagger UI: `http://localhost:8080/swagger-ui.html`.

### With Docker (app + PostgreSQL)

```bash
docker compose up --build
```

This starts the API on port `8080` with the `prod` profile against PostgreSQL 16.

## Authentication

Every `/api/**` request needs the `X-API-Key` header:

```bash
curl -H "X-API-Key: dev-secret-key-change-me" http://localhost:8080/api/v1/tasks
```

The dev key is `dev-secret-key-change-me`. **Change it before any real use:**

```bash
APP_API_KEY="a-long-random-secret" mvn spring-boot:run
```

Without a key (or with a wrong one) you get `401` with a Problem Detail body. The `prod` profile has no fallback key — the app fails fast if `APP_API_KEY` is unset.

## API reference

Base URL: `/api/v1/tasks`

| Method | Endpoint | Description |
| --- | --- | --- |
| `GET` | `/api/v1/tasks` | List tasks (paginated, filtered, searched) |
| `GET` | `/api/v1/tasks/{id}` | Get one task |
| `POST` | `/api/v1/tasks` | Create a task |
| `PUT` | `/api/v1/tasks/{id}` | Replace a task |
| `PATCH` | `/api/v1/tasks/{id}` | Update only the fields sent |
| `DELETE` | `/api/v1/tasks/{id}` | Delete a task |
| `GET` | `/api/v1/tasks/stats` | Counts by status |

### List — pagination, filtering, search, sorting

```bash
# Page 2, 10 per page, highest priority first
curl -H "X-API-Key: dev-secret-key-change-me" \
  "http://localhost:8080/api/v1/tasks?page=1&size=10&sort=priority,desc"

# Only urgent, in-progress tasks assigned to Taimoor, due this week
curl -H "X-API-Key: dev-secret-key-change-me" \
  "http://localhost:8080/api/v1/tasks?status=IN_PROGRESS&priority=URGENT&assignee=taimoor&dueBefore=2026-12-29"

# Search title and description
curl -H "X-API-Key: dev-secret-key-change-me" \
  "http://localhost:8080/api/v1/tasks?search=login%20bug"
```

Query parameters:

| Parameter | Description |
| --- | --- |
| `page` | Zero-based page number (default `0`) |
| `size` | Page size, clamped to 1–100 (default `20`) |
| `sort` | `field,direction`, e.g. `createdAt,desc`, `dueDate,asc` (fields: `createdAt`, `updatedAt`, `dueDate`, `title`, `priority`, `status`) |
| `status` | `TODO`, `IN_PROGRESS`, `DONE`, `CANCELLED` |
| `priority` | `LOW`, `MEDIUM`, `HIGH`, `URGENT` |
| `assignee` | Partial match, case-insensitive |
| `search` | Partial match over title + description, case-insensitive |
| `dueBefore` / `dueAfter` | `yyyy-MM-dd` bounds on the due date |

Response:

```json
{
  "content": [
    {
      "id": 1,
      "title": "Fix login bug",
      "description": "JWT expiry edge case",
      "status": "IN_PROGRESS",
      "priority": "URGENT",
      "assignee": "Taimoor",
      "dueDate": "2026-12-24",
      "createdAt": "2026-12-22T14:00:00Z",
      "updatedAt": "2026-12-22T14:00:00Z"
    }
  ],
  "page": 0,
  "size": 20,
  "totalElements": 1,
  "totalPages": 1,
  "first": true,
  "last": true
}
```

### Create a task

```bash
curl -X POST -H "X-API-Key: dev-secret-key-change-me" \
  -H "Content-Type: application/json" \
  -d '{"title":"Ship v1","description":"First release","priority":"HIGH","assignee":"Taimoor","dueDate":"2026-12-30"}' \
  http://localhost:8080/api/v1/tasks
```

Returns `201 Created` with a `Location` header. `status` is optional and defaults to `TODO`; `dueDate` must be today or later.

### Error responses

All errors use RFC 7807 Problem Details — the same shape for every failure:

```json
{
  "type": "https://github.com/tigerhunyawr-droid/secure-rest-api#error-responses",
  "title": "Validation failed",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "instance": "/api/v1/tasks",
  "errors": {
    "title": "title is required",
    "dueDate": "dueDate must be today or in the future"
  }
}
```

| Status | Meaning |
| --- | --- |
| `400` | Validation failed / malformed JSON / bad parameter — see `errors` |
| `401` | Missing or wrong `X-API-Key` |
| `404` | Task id does not exist |
| `429` | Rate limit exceeded — wait `Retry-After` seconds |
| `500` | Unexpected server error (details are logged, never leaked) |

## Rate limiting

Default: **100 requests per minute per API key** (token bucket). Tune it in `application.properties`:

```properties
app.rate-limit.capacity=100
app.rate-limit.refill-per-minute=100
```

When the bucket is empty the API answers `429 Too Many Requests` with a `Retry-After` header. The limiter is in-memory and dependency-free; for multiple app instances, swap `RateLimiter` for a Redis-backed limiter (e.g. Bucket4j) behind the same `tryConsume` contract.

## Project structure

```
src/main/java/com/taimoor/secureapi/
├── SecureApiApplication.java     # entry point
├── config/
│   ├── SecurityConfig.java       # stateless security, filter chain, headers
│   ├── OpenApiConfig.java        # Swagger/OpenAPI metadata + API-key scheme
│   └── RateLimitProperties.java  # app.rate-limit.* binding
├── controller/
│   └── TaskController.java       # /api/v1/tasks endpoints
├── service/
│   └── TaskService.java          # business rules (defaults, patch, stats)
├── repository/
│   ├── TaskRepository.java       # Spring Data JPA
│   └── TaskSpecification.java    # dynamic filtering/search query
├── model/
│   ├── Task.java                 # JPA entity
│   ├── TaskStatus.java
│   └── Priority.java
├── dto/                          # validated request/response records
├── security/
│   ├── ApiKeyAuthenticationFilter.java
│   └── RateLimiter.java          # token-bucket limiter
├── filter/
│   ├── RateLimitFilter.java      # 429 + Retry-After enforcement
│   └── RequestIdFilter.java      # X-Request-Id tracing
└── exception/
    ├── GlobalExceptionHandler.java  # RFC 7807 Problem Details
    ├── TaskNotFoundException.java
    └── RateLimitExceededException.java
```

## Configuration

| Property | Default | Description |
| --- | --- | --- |
| `APP_API_KEY` (env) | `dev-secret-key-change-me` | API key clients must send (no default in `prod`) |
| `app.rate-limit.capacity` | `100` | Token-bucket size per key |
| `app.rate-limit.refill-per-minute` | `100` | Tokens refilled per minute |
| `app.pagination.max-page-size` | `100` | Largest page a client can ask for |
| `SPRING_PROFILES_ACTIVE` | — | `prod` switches to PostgreSQL (see `application-prod.properties`) |
| `DATABASE_URL` / `DATABASE_USER` / `DATABASE_PASSWORD` | — | PostgreSQL connection for `prod` |

## Tests

```bash
mvn test
```

24 tests: token-bucket unit tests (capacity, per-key isolation, refill timing), service tests against H2 (filtering, search, patch semantics, stats), controller tests (auth, validation, pagination, 404s, request-id echo) and a rate-limit integration test proving the 6th request in a minute gets `429`.

## Security notes

- The API key in `application.properties` is a **dev placeholder**. Set `APP_API_KEY` from your environment or secret manager in production; never commit a real key.
- API keys authenticate *clients*, not people. For per-user login, see Day 1 of this series — [jwt-auth-starter](https://github.com/tigerhunyawr-droid/jwt-auth-starter) — and combine the two.
- `spring.jpa.hibernate.ddl-auto` is `create-drop` for local dev and `update` for `prod`. For a managed deployment, add Flyway/Liquibase migrations and switch to `validate`.
- Run behind HTTPS in production (e.g. behind a reverse proxy) — API keys in headers are only safe over TLS.

## Roadmap

- [ ] Redis-backed rate limiting for multi-instance deployments
- [ ] Flyway migrations for the `prod` profile
- [ ] Per-key quotas and an admin endpoint to rotate keys
- [ ] Audit log of who changed what

## License

MIT — see [LICENSE](LICENSE).

# C4 Container Architecture — Auction Platform

```mermaid
flowchart TD
    User["User (Guest / Bidder / Seller / Admin)"] --> SPA["Frontend SPA\n(React 18, Vite, Zustand, Tailwind, STOMP.js)"]

    SPA -->|HTTPS REST / JSON (RFC 9457 Errors)| API["Auction Platform Backend\n(Spring Boot 3.3 Modular Monolith - Java 21)"]
    SPA <-->|WebSocket / STOMP (/ws)| API

    API -->|JDBC / Spring Data JPA + Flyway V1..V4| DB[("PostgreSQL 16\n(Core Tables, processed_events, dead_letter_events)")]
    API <-->|Keyspace Events, Cache, JWT Blacklist| Redis[("Redis\n(TTL Scheduler, Cache, Blacklist)")]

    API -->|HMAC Redirect / IPN Callback| PayGW["Payment Gateways\n(VNPay & MoMo)"]
    API -->|CCCD OCR| FPT["FPT.AI eKYC API"]
    API -->|Public / Private Media| Cloud["Cloudinary Storage"]
    API -->|Phone OTP / OAuth2| AuthExt["Firebase Auth / Google & Facebook OAuth2"]
```

## Runtime Notes
- **API Context Path:** `/AuctionPlatform` on default port `8080`.
- **Database Tests:** Spring profile `test` runs H2 in `MODE=PostgreSQL` (`ddl-auto: create-drop`) with enum domains defined in `Backend/src/test/resources/schema.sql`.
- **Observability:** `CorrelationIdFilter` injects `X-Correlation-Id` into SLF4J MDC, response headers, RFC 9457 `ProblemDetail`, `dead_letter_events`, and `@Async` worker threads via `AsyncConfig`'s `MdcTaskDecorator`.

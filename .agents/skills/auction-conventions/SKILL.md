---
name: auction-conventions
description: "Apply Auction Platform Clean DDD v3.0 architecture, Integration Events, API/RFC 9457 error contracts, concurrency locks, and Soft Editorial UI rules. Use on any code or config change."
---

# Auction Platform Conventions

## 1. Backend Architecture (Clean DDD v3.0)
- **Strict Layer Dependency:** `Presentation -> Application -> Domain <- Infrastructure`.
  - `domain/`: Pure Java only (no Spring/JPA/Hibernate/Jackson annotations). Core entities (`Auction`, `User`, `Order`, `Wallet`, `Product`, `Dispute`) extend `AggregateRoot`; repositories extend `RepositoryPort`.
  - `application/`: Owns `port/in/*UseCase`, `port/out/*Port`, `application/event/*IntegrationEvent`, commands/output DTOs, and services. Never import another bounded context's packages from `application/`.
  - `infrastructure/`: Owns JPA `@Entity` (`infrastructure/persistence/entity/`), package-private `*JpaRepository`, `*RepositoryImpl`, `*Adapter`, `*IntegrationEventBridge`, and `@Scheduled` tasks.
  - `presentation/`: Controllers inject `*UseCase` only, validate with `@Valid`, and return direct DTOs or `PaginatedResult<T>`.
- **Banned Legacy Patterns:** Never use `APIResponse`, `PageImpl`/`Page` in API contracts, or `@Value` (use `@ConfigurationProperties` records).

## 2. Events, Concurrency & Financial Rules
- **Domain vs Integration Events:** Raise internal `domain/event/*` inside `AggregateRoot`; translate to immutable `application/event/*IntegrationEvent` (`implements IntegrationEvent`) via `*IntegrationEventBridge`. Cross-module `@Async("eventTaskExecutor")` `@TransactionalEventListener(AFTER_COMMIT)` listeners wrap work in `ReliableIntegrationEventRunner` (`processed_events` + `dead_letter_events`, NO Transactional Outbox).
- **Locking & Idempotency:** Pair `PESSIMISTIC_WRITE` (`FOR UPDATE`) with `@Version` (`Long version` preserved in domain + MapStruct) on `Auction`, `Wallet`, `Order`; keep gateway callbacks (`ux_transactions_gateway_tx`) and `initiateOrderPayment` idempotent.
- **Hibernate `NAMED_ENUM` + H2 Rule:** Write enum JPQL queries with scalar `CAST(e.status AS String) = :status` passing `status.name()`.
- **HTTP & Error Contract:** 1-based pagination (`page=1`), RFC 9457 `ProblemDetail` (`GlobalExceptionHandle`, i18n `vi`/`en`), `409 Conflict` for optimistic/integrity conflicts.

## 3. Frontend Rules (React + Vite + Tailwind)
- Structure under `Frontend/src/{app,features,entities,pages,shared}`; use Zustand (`useAuthStore`) with `isHydrating` wait on `/admin/*` F5 reload; route winning notifications to `/profile/orders` and `/orders/:orderId/pay`.
- UI Style: **Soft Editorial** (`#faf7f1` bg, `#1c1815` text, `#e8e2d5`/`#d8d1c9` borders, `#9A6A2F` accent), **`Nunito`** font only, Bento Grid, GSAP animations with `prefers-reduced-motion`.

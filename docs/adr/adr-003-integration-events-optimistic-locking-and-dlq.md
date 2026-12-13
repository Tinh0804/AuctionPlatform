# ADR-003: Integration Events, Optimistic Locking, and Async Event Reliability

- **Status:** Accepted
- **Date:** 2026-12-13

## Context

Following the Clean Architecture v3.0 migration (`ADR-001`) and business logic fixes, an architectural review highlighted four remaining structural risks:
1. Cross-module event listeners (`notification`, `payment`) imported another bounded context's internal `domain.event.*` types directly.
2. Critical financial/bidding entities relied solely on pessimistic locks without `@Version` defense-in-depth, and optimistic/constraint conflicts fell through to HTTP `500`.
3. `@Async("eventTaskExecutor")` did not propagate SLF4J `MDC` (`correlationId`), lacked `AsyncUncaughtExceptionHandler`, and had no retry, consumer idempotency, or dead-letter tracking for failed `AFTER_COMMIT` handlers.
4. Transactional Outbox infrastructure was explicitly excluded as unnecessary complexity for the current modular monolith deployment.

## Decision

1. **Separate Integration Events from Domain Events:**
   - Domain models continue raising internal `modules/{ctx}/domain/event/*` records.
   - Public cross-module event contracts live under `modules/{ctx}/application/event/*IntegrationEvent` implementing `shared.application.event.IntegrationEvent` (with unique `UUID eventId` and primitive/ID payloads only).
   - Synchronous in-module `@EventListener` bridges (`AuctionIntegrationEventBridge`, `PaymentIntegrationEventBridge`) convert domain events into integration events inside the active transaction so downstream `@TransactionalEventListener(phase = AFTER_COMMIT)` consumers only see committed state.
   - `ArchitectureBoundaryTest` now rejects cross-context imports of `.domain.` packages (including `domain.event`) and validates DAG acyclicity via DFS.
2. **Async Reliability Without Transactional Outbox:**
   - `ReliableIntegrationEventRunner` executes state-mutating async consumers inside a `REQUIRES_NEW` transaction with up to 3 attempts (`100ms`, `300ms` backoff), atomic deduplication via `processed_events(event_id, consumer_name)`, and failure persistence to `dead_letter_events` (capturing serialized payload, error message, retry count, and `correlation_id`).
   - High-frequency UI WebSocket broadcasts (`onBidPlaced`) use `runWithRetry` without writing `processed_events` per bid to avoid extra DB writes.
3. **Optimistic Locking & Conflict Mapping:**
   - Add `@Version` (`Long version`) to `AuctionEntity`, `WalletEntity`, and `OrderEntity` (round-tripped through domain models + MapStruct), plus Flyway `V4` migration and `ux_auction_records_auction_rank`.
   - Map `OptimisticLockingFailureException`, `CannotAcquireLockException`, and `DataIntegrityViolationException` to HTTP `409 Conflict` in `GlobalExceptionHandle`.
4. **MDC Propagation Across Async Tasks:**
   - `AsyncConfig` implements `AsyncConfigurer` with an `MdcTaskDecorator` preserving/clearing `MDC` context across `eventTaskExecutor`, `CallerRunsPolicy`, and `AsyncUncaughtExceptionHandler`.

## Consequences

- Cross-module domain internals are fully isolated and mechanically enforced by `ArchitectureBoundaryTest` (`14/14` checks).
- Every async consumer failure is retried and captured in `dead_letter_events` with full `correlationId` traceability.
- Revisit triggers remain the same: introduce an external broker + Outbox only if moving to multi-service deployment or requiring automatic background DLQ replay workers.

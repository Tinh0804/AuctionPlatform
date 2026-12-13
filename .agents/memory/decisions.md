# Engineering Decisions & Lessons Learned

## Architecture & Module Contracts
- **Clean Architecture v3.0 (Modular Monolith + Hexagonal + Clean DDD):** 6 bounded contexts (`identity`, `product`, `auction`, `payment`, `dispute`, `notification`) enforce `Presentation -> Application -> Domain <- Infrastructure`. Legacy `APIResponse`, `PageImpl`, and `@Value` are banned and guarded by `ArchitectureBoundaryTest`.
- **Integration Events vs Domain Events:** Domain models raise immutable internal `domain/event/*` records; synchronous in-module bridges (`*IntegrationEventBridge`) publish `modules/{ctx}/application/event/*IntegrationEvent` (`implements IntegrationEvent` with `eventId`) so cross-module listeners never import another module's `domain` package.

## Persistence, Concurrency & Scheduler Pitfalls
- **Hibernate 6 `NAMED_ENUM` + H2 `ClassCastException`:** Derived queries (`findByStatusIn...`) or enum `IN` collections with `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` throw `ClassCastException: Enum cannot be cast to [B` in `VarbinaryJdbcType` on H2 `PostgreSQL` mode. **Fix:** Use JPQL `CAST(e.status AS String) = :status` passing `status.name()` (iterating small status lists if needed).
- **Optimistic `@Version` with MapStruct `em.merge()`:** Entities carrying `@Version` (`AuctionEntity`, `WalletEntity`, `OrderEntity`) must preserve their opaque `Long version` token on the corresponding Domain Model so MapStruct round-trips it cleanly instead of passing `version = null` during updates.
- **Dual-Layer Auction Scheduler:** Keep `Auction.status` as `ACTIVE` during anti-snipe extensions (never switch to `EXTENDED`), reschedule Redis closure TTL immediately on extend, and back Redis TTL with `AuctionLifecycleScheduler` sweeping the DB every 15s (`APPROVED` activation, overdue `ACTIVE`/`EXTENDED` closure, expired `PENDING_PAYMENT` `AuctionRecord`s).

## Financial & Event Reliability Rules
- **`WalletStatus.FROZEN` Separation:** Block user-initiated `freezeBalance`, `deductBalance`, and `ensureNotFrozen()` with `WalletFrozenException`, while keeping `unfreezeBalance`, `deductFrozenBalance`, and `addBalance` operational so system settlements, refunds, and dispute payouts never deadlock.
- **Unified Escrow Fee Collection:** Both `confirmDeliveryAndReleaseEscrow`, `completeOrderWithReview`, and `PaymentDisputeService.settleSellerWin` deduct `platformFee` (default 5%) from `frozenBalance` into the **system admin wallet** (`UserPort.findAdminUser()`), never the acting staff member's personal wallet.
- **Async Event Reliability (No Outbox):** Use `@Async("eventTaskExecutor")` + `@TransactionalEventListener(AFTER_COMMIT)` wrapped in `ReliableIntegrationEventRunner` (3-attempt retry/backoff, atomic `processed_events` deduplication per `(event_id, consumer_name)`, and `dead_letter_events` DLQ), with `AsyncConfig` propagating SLF4J `MDC` (`correlationId`) via `TaskDecorator`.

## Documentation & Spec Workflow
- **NotebookLM Modular Specs (`docs/specs/README.md`):** Target `v2.0` specs (17 files: `README.md`, `00`–`13`, `rbac.md`, `_REVIEW-NOTES.md` covering `MOD-01..13`, `BR-01..42`, `NFR-01..16`, `ADR-01..18`) live centrally on NotebookLM `2839fe57-1272-416f-be14-419a6967a377` via `.mcp.json` (`gemini-notebook-mcp`); repo keeps only `docs/specs/README.md` mapping specs to backend modules (distinguishing implemented `As-Is` vs `To-Be v2.0`).

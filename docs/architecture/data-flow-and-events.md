# Data Flow & Event Architecture

## 1. Cross-Context Communication Patterns

1. **Synchronous Queries & Commands (Respecting DAG & DIP):**
   - Downstream consumer defines `application/port/out/*Port` and implements it in `infrastructure/adapter/` by calling the provider's `application/port/in/*UseCase`.
   - For inverse-DAG needs (e.g., `auction` reserving deposit in `payment`), `auction` defines `DepositReservationPort` (`port/out`) and `payment` implements it via `AuctionDepositReservationAdapter` (Dependency Inversion).
2. **Domain Events vs Integration Events:**
   - **Internal Domain Events (`modules/{m}/domain/event/*`):** Raised inside `AggregateRoot` via `addDomainEvent(...)` and pulled after persistence (`auction.pullDomainEvents()`).
   - **Cross-Context Integration Events (`modules/{m}/application/event/*IntegrationEvent`):** Immutable Java `record`s implementing `IntegrationEvent` (`UUID eventId`, `LocalDateTime occurredOn`, primitives/IDs only). Translated synchronously in-transaction by `*IntegrationEventBridge` so external listeners never import another module's `domain` package.

## 2. Reliable Async Event Pipeline (No Outbox)

```mermaid
sequenceDiagram
    participant Tx as "Module A Service (@Transactional)"
    participant Bridge as "*IntegrationEventBridge (@EventListener)"
    participant Runner as "ReliableIntegrationEventRunner (@Async AFTER_COMMIT)"
    participant DB as "processed_events & Consumer DB"
    participant DLQ as "dead_letter_events"

    Tx->>Bridge: DomainEvent (within active tx)
    Bridge->>Tx: Publish IntegrationEvent (with UUID eventId)
    Note over Tx: Transaction COMMITS to PostgreSQL
    Tx-->>Runner: @TransactionalEventListener(AFTER_COMMIT) + MDC TaskDecorator
    alt First time seeing (event_id, consumer_name)
        Runner->>DB: REQUIRES_NEW tx: handler() + insert processed_events (retry up to 3x: 100ms, 300ms)
        opt Exhausted all 3 attempts
            Runner->>DLQ: Persist failed payload, error, retryCount & correlationId
        end
    else Already in processed_events
        Runner-->>Runner: Skip idempotently
    end
```

## 3. Auction Lifecycle & WebSocket Flow
- **Dual-Layer Scheduling:** Redis keyspace expirations provide sub-second activation/closure/payment-expiry triggers; `AuctionLifecycleScheduler` sweeps the DB every `15s` (`app.scheduler.sweep-interval-ms`) as the guaranteed fallback.
- **Realtime Updates:** `NotificationEventListener.onBidPlaced` runs `@Async` on `AFTER_COMMIT` with retry/DLQ (`runWithRetry`, skipping `processed_events` DB write to preserve bid throughput) and broadcasts `NEW_BID` to `/topic/auction/{auctionId}`.

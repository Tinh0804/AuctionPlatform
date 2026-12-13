# Database, Concurrency Locking & Caching Strategy

## 1. Schema Governance & Flyway Migrations
Migrations live in `Backend/src/main/resources/db/migration/`:
- `V1__migrate_legacy_schema_to_clean_ownership.sql` — Initial schema ownership & enum alignment.
- `V2__add_category_image_url.sql` — Category image URL column.
- `V3__add_auction_pricing_and_transaction_ledger.sql` — `auctions.reserve_price`, `auctions.buy_now_price`, `transactions.balance_after`, and partial unique index `ux_transactions_gateway_tx (gateway_provider, gateway_tx_id) WHERE gateway_tx_id IS NOT NULL`.
- `V4__add_optimistic_locking_and_event_reliability.sql` — `@Version` `version` columns on `auctions`, `wallets`, `orders`; `ux_auction_records_auction_rank (auction_id, winning_rank)`; tables `processed_events` and `dead_letter_events`.

> **Environment Rule:** Tests run H2 (`PostgreSQL` mode, `create-drop`); Production deployments should enable `FLYWAY_ENABLED=true` and `JPA_DDL_AUTO=validate`.

## 2. Defense-in-Depth Concurrency Controls

| Entity / Table | Pessimistic Lock (`FOR UPDATE`) | Optimistic Lock (`@Version`) | Unique DB Constraints |
| :--- | :--- | :--- | :--- |
| **`AuctionEntity`** | `findByIdWithLock` on `placeBid`, `closeAuction`, sweep activation | `@Version Long version` | — |
| **`AuctionRecordEntity`** | `findByIdWithLock` on `handlePaymentExpiry` | — | `ux_auction_records_auction_rank (auction_id, winning_rank)` |
| **`AuctionRegistrationEntity`** | Guarded via `Auction` lock | — | `UNIQUE (auction_id, user_id)` |
| **`WalletEntity`** | `findByIdForUpdate` / `findByUserIdForUpdate` on deposits, withdrawals, order pay, escrow release, disputes | `@Version Long version` | `UNIQUE (user_id)` |
| **`TransactionEntity`** | `findByIdForUpdate` in `PaymentService.processCallback` | — | `ux_transactions_gateway_tx (gateway_provider, gateway_tx_id)` |
| **`OrderEntity`** | `findByIdForUpdate` on payment, shipping, delivery/review, admin cancel, dispute settle | `@Version Long version` | — |

Any `OptimisticLockingFailureException`, `CannotAcquireLockException`, or `DataIntegrityViolationException` is mapped by `GlobalExceptionHandle` to **HTTP `409 Conflict`** (`CONCURRENCY_CONFLICT` / `DATA_CONFLICT`, RFC 9457).

## 3. Redis Responsibilities
1. **TTL Scheduling Accelerator:** Activation, closure (rescheduled on anti-snipe extensions), and 48h payment expiry keys.
2. **JWT Blacklist:** Stores revoked `jti` tokens on logout or account deactivation until token expiry.
3. **Cache Layer (`spring.cache.type=redis`):** Available for catalog/read caching (`type: none` under `test` profile).

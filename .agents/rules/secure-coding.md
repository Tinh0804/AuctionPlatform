---
name: secure-coding
description: "Enforce input validation, resource ownership guards, concurrency locks, callback idempotency, and PII masking."
type: rule
applies_when: [always]
priority: high
enforcement: flexible
---

# Secure Coding Standards

1. **Input Validation & Injection Defense:** Validate all request DTOs (`@Valid`, `@NotBlank`, `@Positive`, `@Size`) and use parameterized JPA/JPQL queries only.
2. **Authorization & Ownership:** Pair `@PreAuthorize` role checks with explicit resource ownership checks (`buyerId`, `sellerId`, `userId`, `claimantId`) inside application services/domain methods.
3. **Financial Integrity & Concurrency:**
   - Guard money-mutating paths (`Auction`, `AuctionRecord`, `Wallet`, `Transaction`, `Order`) with `PESSIMISTIC_WRITE` (`FOR UPDATE`) and `@Version` optimistic locking.
   - Keep gateway callbacks (`PaymentService.processCallback`), order creation, and `@Async` event consumers idempotent (`processed_events` + unique DB indexes).
   - Respect `WalletStatus.FROZEN` for user-initiated spend/freeze while keeping settlement/refund paths unblocked.
4. **PII & Secrets Hygiene:** Mask bank account numbers and national IDs (`****1234`), store eKYC documents privately, and never log passwords, wallet PINs, or JWT/refresh tokens.

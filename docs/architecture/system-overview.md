# System Overview — Auction Platform

> **Scope:** Standalone Online Auction & Escrow Platform (Web SPA + Modular Monolith Backend).
> **Related Docs:** [c4-container.md](./c4-container.md) · [module-boundaries.md](./module-boundaries.md) · [Backend/ARCHITECTURE.md](../../Backend/ARCHITECTURE.md)

## 1. Architecture Style
Auction Platform is a **Modular Monolith** built with **Clean Architecture + Hexagonal (Ports & Adapters) + Clean DDD v3.0**:
- **Frontend (`Frontend/`):** React 18, Vite 4, Tailwind CSS, React Router, Zustand, SockJS/STOMP client, GSAP animations (`Nunito` Soft Editorial UI).
- **Backend (`Backend/`):** Java 21, Spring Boot 3.3, Spring Security (JWT OAuth2 Resource Server + Google/Facebook OAuth2), Spring Data JPA (PostgreSQL / H2 for tests), Flyway (`V1`–`V4`), Redis (TTL scheduler, cache, JWT blacklist), WebSocket/STOMP, MapStruct, RFC 9457 `ProblemDetail` with `vi`/`en` i18n.

## 2. Core Capabilities
1. **Identity & eKYC (`identity`):** Local auth, OAuth2 exchange, JWT rotation/blacklist, address book, FPT.AI CCCD eKYC (`private` Cloudinary storage), user reputation tracking.
2. **Catalog (`product`):** Categories with images and auction asset metadata.
3. **Auctions & Realtime Bidding (`auction`):** Price-threshold auto-approval (`< 50M`), `reservePrice`, `buyNowPrice`, concurrent bidding (`FOR UPDATE` + `@Version`), anti-snipe 5-minute window + Redis TTL reschedule, dual-layer DB sweeper (`15s`), Top-3 `AuctionRecord` & 48h standby promotion.
4. **Wallet, Payment & Escrow (`payment`):** `available` vs `frozen` wallet balances, 6-digit BCrypt PIN, VNPay/MoMo deposits & order payments (callback idempotency + `ux_transactions_gateway_tx`), `Transaction` ledger (`balance_after`), escrow settlement & unified 5% `platformFee` to the system admin wallet.
5. **Dispute Arbitration (`dispute`):** Evidence-backed buyer disputes (7-day window, up to 5 images), `DISPUTED` escrow lock, admin `BUYER_WIN` / `SELLER_WIN` resolution.
6. **Notifications (`notification`):** In-app notification inbox and realtime STOMP broadcasts (`AFTER_COMMIT`).

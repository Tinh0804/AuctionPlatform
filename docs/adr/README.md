# Architecture Decision Records (ADR)

This directory tracks significant architectural decisions for **Auction Platform**.

## Index

| ADR | Title | Status | Date |
| :--- | :--- | :---: | :--- |
| [ADR-001](./adr-001-bounded-context-contracts.md) | Published application contracts between bounded contexts | Accepted | 2026-09-16 |
| [ADR-002](./adr-002-integrate-main-without-restoring-legacy-layers.md) | Integrate main features without restoring legacy layers | Accepted | 2026-08-28 |
| [ADR-003](./adr-003-integration-events-optimistic-locking-and-dlq.md) | Integration Events, Optimistic Locking, and Async Event Reliability | Accepted | 2026-12-13 |

## Conventions
- Name files `adr-NNN-<kebab-case-title>.md` using zero-padded 3-digit sequence numbers.
- Status values: `Proposed`, `Accepted`, `Superseded by ADR-NNN`, `Deprecated`.
- Include **Context**, **Decision**, and **Consequences** sections; never delete accepted ADRs (mark `Superseded` instead).

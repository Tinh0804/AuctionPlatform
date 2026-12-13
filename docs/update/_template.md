# Behavioral / Spec Change Note — `<YYYYMMDDHHMMSS>-<module>`

- **Date:** `YYYY-MM-DD HH:mm (+07:00)`
- **Module / Bounded Context:** `<identity | product | auction | payment | dispute | notification | frontend>`
- **Related Specs / ADRs:** `<e.g., BR-12, FR-11, PERM auction:bid, ADR-003>`

## Context
Briefly describe why this change was made (bug fix, business requirement, or edge case).

## Before
- Describe the prior observable behavior, pricing/limit/fee calculation, status transition, or DTO/error contract.

## After
- Describe the updated behavior, new validation/rule, status transition, or DTO/error contract.

## Impact & Migrations
- **API / DTO Impact:** `<None | List breaking/non-breaking payload changes>`
- **Database / Flyway:** `<None | Vn__migration_name.sql>`
- **i18n / Error Codes:** `<None | New ErrorCode / DomainErrorCode keys>`

## Verification
- Commands run after the final edit and observed results (`mvn test`, `npm run build`, etc.).

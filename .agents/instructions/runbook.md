# Verification & Operations Runbook

## 1. Command Verification Matrix

| Change Scope | Focused Check (During Iteration) | Full Check (Before Reporting Done) |
| :--- | :--- | :--- |
| **Architecture / Imports / Entities** | `cd Backend && mvn test -Dtest=ArchitectureBoundaryTest` | `cd Backend && mvn clean compile && mvn test` |
| **Auction / Bidding / Scheduler** | `cd Backend && mvn test -Dtest=AuctionServiceAntiSnipeTest,AuctionAntiSnipeTest` | `cd Backend && mvn clean compile && mvn test` |
| **Payment / Wallet / Order / Dispute** | `cd Backend && mvn test -Dtest=PaymentServiceTest,WalletTest,OrderAndDisputeBusinessRulesTest` | `cd Backend && mvn clean compile && mvn test` |
| **Identity / Security / Advice** | `cd Backend && mvn test -Dtest=AdminUserServiceTest,UserTest,JwtTokenProviderTest,GlobalExceptionHandleTest` | `cd Backend && mvn clean compile && mvn test` |
| **Event Reliability / Async MDC** | `cd Backend && mvn test -Dtest=ReliableIntegrationEventRunnerTest` | `cd Backend && mvn clean compile && mvn test` |
| **Spring Context / H2 JPA Queries** | `cd Backend && mvn test -Dtest=AuctionplatformApplicationTests` | `cd Backend && mvn clean compile && mvn test` |
| **Frontend (React / Vite / Tailwind)** | `cd Frontend && npm run build` | `cd Frontend && npm run build` |
| **Docs / Agent Policies Only** | Verify markdown links & YAML frontmatter | `cd Backend && mvn test -Dtest=ArchitectureBoundaryTest` (if paths moved) |

## 2. Database & Environment Notes

- **Test Profile (`test`):** Runs H2 in `MODE=PostgreSQL` with `ddl-auto: create-drop` and `Backend/src/test/resources/schema.sql` enum domains. Note: any `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` JPQL filter must use `CAST(e.status AS String) = :status` (scalar string) so both H2 and PostgreSQL execute identically.
- **Production Schema Management:** Flyway migrations live at `Backend/src/main/resources/db/migration/` (`V1`–`V4`). Production deployments should run with `FLYWAY_ENABLED=true` and `JPA_DDL_AUTO=validate`; verify migrations on backup before rolling out (`deploy/README.md`).
- **Incremental Maven Note:** On APFS timestamps, if multiple rapid edits occur within 1 second, prefer `mvn clean compile` / `mvn clean test` when verifying changed test classes.

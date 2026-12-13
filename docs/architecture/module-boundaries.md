# Bounded Contexts & Module Boundaries (Single Source of Truth)

> **Enforcement:** Every dependency rule below is mechanically verified by [`ArchitectureBoundaryTest.java`](../../Backend/src/test/java/com/ecommerce/auctionplatform/ArchitectureBoundaryTest.java) (`14/14` tests).

## 1. The 6 Business Bounded Contexts

| Context | Package (`modules.*`) | Core Aggregate Root(s) | Allowed Upstream Dependencies |
| :--- | :--- | :--- | :--- |
| **`identity`** | `modules.identity` | `User` | *(none)* |
| **`product`** | `modules.product` | `Product` | *(none)* |
| **`auction`** | `modules.auction` | `Auction` | `identity`, `product` |
| **`payment`** | `modules.payment` | `Order`, `Wallet` | `identity`, `product`, `auction` |
| **`notification`** | `modules.notification` | *(Notification entity)* | `identity`, `auction`, `payment` |
| **`dispute`** | `modules.dispute` | `Dispute` | `identity`, `product`, `auction`, `payment`, `notification` |

## 2. Acyclic Dependency DAG

```mermaid
flowchart LR
    ID[identity]
    PROD[product]
    AUC[auction]
    PAY[payment]
    NOTI[notification]
    DISP[dispute]

    AUC --> ID
    AUC --> PROD
    PAY --> ID
    PAY --> PROD
    PAY --> AUC
    NOTI --> ID
    NOTI --> AUC
    NOTI --> PAY
    DISP --> ID
    DISP --> PROD
    DISP --> AUC
    DISP --> PAY
    DISP --> NOTI
```

## 3. Clean Architecture Layer Rules (Per Module)

1. **`domain/`:** Pure Java only (zero Spring, JPA, Hibernate, or Jackson imports). Contains `AggregateRoot`, entities, immutable Value Objects, `domain/event/*`, `domain/exception/*` (`DomainException`), and pure `domain/repository/*` interfaces extending `RepositoryPort`.
2. **`application/`:** Contains `port/in/*UseCase`, `port/out/*`, `application/event/*IntegrationEvent`, commands/responses, and services. Never depends on `.presentation.`, `.infrastructure.`, or another business context.
3. **`infrastructure/`:** Owns JPA `@Entity` classes (`infrastructure/persistence/entity/`), package-private `*JpaRepository` interfaces, repository adapters, cross-context adapters implementing another context's `port.out` via its `port.in`, `*IntegrationEventBridge`, and schedulers. Cross-context infrastructure may **never** touch another module's `domain.*` package.
4. **`presentation/`:** REST controllers inject `port/in/*UseCase` only (never concrete services or repositories) and expose presentation-owned DTOs or 1-based `PaginatedResult<T>`.

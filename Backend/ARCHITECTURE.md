# ARCHITECTURE.md – Auction Platform Backend

> **MỤC ĐÍCH TÀI LIỆU:**
> Đây là kim chỉ nam kiến trúc bắt buộc dành cho **AI Coding Agents** và **Developers** trước khi đọc, viết hoặc sửa đổi bất kỳ dòng mã nào.
> 
> **Phiên bản: v3.0 (Modular Monolith + Hexagonal + Clean DDD)**
> - **Trạng thái:** Toàn bộ 6 bounded contexts (`auction`, `payment`, `identity`, `product`, `notification`, `dispute`) và `shared` đã hoàn tất chuẩn hóa kiến trúc cốt lõi v3.0.
> - **Gold Standard (Module Mẫu):** `com.ecommerce.auctionplatform.modules.auction`.

---

## 1. TỔNG QUAN KIẾN TRÚC & QUY TẮC PHỤ THUỘC (DEPENDENCY RULE)

Dự án áp dụng **Domain-Driven Design (DDD)** kết hợp **Hexagonal Architecture (Ports & Adapters)**.

```
┌─────────────────────────────────────────────────────────────┐
│                   PRESENTATION LAYER                         │
│   REST Controllers · Request DTOs · Response DTOs           │
│   @CurrentUser Resolver · ResultResponseBodyAdvice           │
├─────────────────────────────────────────────────────────────┤
│                   APPLICATION LAYER                          │
│   Use Cases (Port/In) · Output Models · Commands            │
│   Driven Ports (Port/Out) · Application Services             │
├─────────────────────────────────────────────────────────────┤
│                    DOMAIN LAYER (TRUNG TÂM)                 │
│   AggregateRoot · Entities · Value Objects (Immutable)       │
│   Domain Events · Domain Exceptions · Domain Repository Port │
├─────────────────────────────────────────────────────────────┤
│                 INFRASTRUCTURE LAYER                         │
│   JPA Entities · Spring Data Repositories · RepositoryImpl   │
│   External Adapters (Cloudinary, VNPay) · Async Listeners   │
└─────────────────────────────────────────────────────────────┘
```

### 1.1. Chiều phụ thuộc bất biến (BẮT BUỘC)
```
Presentation ──► Application ──► Domain ◄── Infrastructure
```
1. **Domain là trung tâm tuyệt đối:** Không bao giờ import bất kỳ thư viện ngoài nào (Spring, Hibernate, Jackson...). Domain chỉ chứa Java thuần (POJO/Records) + Lombok compile-time.
2. **Application chỉ phụ thuộc Domain & Shared Kernel:** Giao tiếp ra ngoài qua các `port.in` (Use Cases) và `port.out` (Driven Ports).
3. **Infrastructure là tầng phục vụ:** Nơi duy nhất chứa `@Entity`, `@Table`, Spring Data JPA, Redis, Cloudinary. Implement các `port.out` và `domain/repository`.
4. **Không tạo vòng lặp phụ thuộc (Acyclic Dependencies):** Giữa các bounded contexts chỉ giao tiếp một chiều qua **Port/Out + Adapter** hoặc **Domain Events** (xem Mục 6).

---

## 2. CHUẨN GIAO TIẾP HTTP & PHẢN HỒI API (THAY ĐỔI CỐT LÕI v3.0)

> ⚠️ **LƯU Ý QUAN TRỌNG DÀNH CHO AI:**
> `APIResponse<T>` và `PageQuery` cũ đã bị **xóa bỏ hoàn toàn**. **TUYỆT ĐỐI KHÔNG** tạo lại wrapper `APIResponse<T>` hay dùng `org.springframework.data.domain.Page` ở tầng Presentation/Application.

### 2.1. Phản hồi thành công (Success Response)
* **Single Object (GET / POST):** Trả về **trực tiếp DTO** (không bọc vỏ bọc JSON nào khác).
  - Tạo mới thành công: Trả HTTP status `201 Created` kèm DTO tạo mới (`@ResponseStatus(HttpStatus.CREATED)`).
  - Cập nhật / Xóa thành công không cần dữ liệu: Trả HTTP status `204 No Content` (`@ResponseStatus(HttpStatus.NO_CONTENT)`).
* **Danh sách phân trang (Pagination):** BẮT BUỘC trả về `PaginatedResult<T>` chuẩn 1-based index (từ package `shared.application.pagination`):
```json
{
  "items": [
    { "id": "...", "productName": "Đồng hồ Rolex", "currentPrice": 50000000 }
  ],
  "meta": {
    "page": 1,
    "limit": 12,
    "total": 36,
    "totalPages": 3,
    "hasNextPage": true,
    "hasPreviousPage": false
  }
}
```

### 2.2. Phản hồi lỗi (Error Response — RFC 9457 ProblemDetails)
Tất cả các lỗi (Validation, Business Violation, Not Found, Security, Database...) đều được chặn tại [`GlobalExceptionHandle`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/shared/presentation/advice/GlobalExceptionHandle.java) và trả về định dạng chuẩn **RFC 9457**:
```json
{
  "type": "https://api.auctionplatform.com/problems/auction-not-found",
  "title": "Not Found",
  "status": 404,
  "detail": "Không tìm thấy phiên đấu giá",
  "code": "AUCTION_NOT_FOUND",
  "correlation_id": "c1f7a048-bbf7-4226-9f4a-9775cf02472b"
}
```
* **Mã truy vết (`correlation_id` / `trackId`):** Tự động sinh bởi `CorrelationIdFilter`, gắn vào Response Header (`X-Correlation-Id`) và nhúng trực tiếp vào JSON `ProblemDetail` khi có lỗi để Frontend hiển thị và Dev tra cứu log production.
* **Đa ngôn ngữ (i18n):** Tự động đọc header `Accept-Language` (`vi` hoặc `en`) để dịch `detail` tương ứng từ `messages_*.properties`.

---

## 3. QUY TẮC RESULT PATTERN & XỬ LÝ LỖI NGHIỆP VỤ

Áp dụng đúng ma trận quyết định đã thống nhất:

| Tình huống | Phương án sử dụng |
| :--- | :--- |
| **Thành công** | `Result.ok(data)` hoặc trả trực tiếp Object |
| **Nghiệp vụ có nhiều nhánh rẽ dự kiến được** (VD: kiểm tra cọc, đặt giá, khuyến mãi) | Trả về `Result<T, ErrorCode>` |
| **Dữ liệu không tồn tại** (Order/Auction not found) | Ném `AppException(ErrorCode.xxx)` |
| **Sai trạng thái / Vi phạm business invariant** | Ném `DomainException(DomainErrorCode.xxx)` |
| **Validation request đầu vào** | Jakarta Bean Validation (`@Valid`, `@NotNull`...) |
| **Authentication / Authorization** | Spring Security (`@PreAuthorize`) |
| **Database error / Bug bất ngờ** | Ném Exception để `@RestControllerAdvice` bắt |

### Cơ chế kết hợp mượt mà tại Controller:
Nhờ có [`ResultResponseBodyAdvice`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/shared/presentation/advice/ResultResponseBodyAdvice.java), Controller có thể trả thẳng `Result<T, ErrorCode>`.
- Nếu là `Ok`: Tự động unwrap lấy `T` trả về client với HTTP 200.
- Nếu là `Err`: Tự động ném `AppException(errorCode)` với Stack Trace rỗng (siêu nhanh) để `GlobalExceptionHandle` bắt và format `ProblemDetail`.

---

## 4. TỔ CHỨC CẤU TRÚC THƯ MỤC CỦA MỘT MODULE CHUẨN (MẪU: `auction`)

```
com.ecommerce.auctionplatform.modules.{module}/
│
├── domain/
│   ├── model/                  # AggregateRoot & Entities (POJO thuần, extends AggregateRoot)
│   ├── valueobject/            # Value Objects (Records bất biến: AuctionTimeWindow, SearchCriteria...)
│   ├── enums/                  # Domain Enums (AuctionStatus, DepositStatus...)
│   ├── event/                  # Domain Events (Records implements DomainEvent)
│   ├── exception/              # Domain Exceptions (extends DomainException)
│   ├── repository/             # Domain Repository Ports (Interface thuần, extends RepositoryPort)
│   └── service/                # Domain Services (Logic liên quan nhiều Aggregate, implements DomainService)
│
├── application/
│   ├── port/
│   │   ├── in/                 # Input Ports (UseCases - Controller phụ thuộc vào đây)
│   │   └── out/                # Output Ports (CatalogPort, SchedulePort, UserPort...)
│   ├── event/                  # Integration Events (Records implements IntegrationEvent + eventId)
│   ├── service/                # Application Services (Implement port/in, điều phối nghiệp vụ)
│   ├── dto/
│   │   ├── command/            # Command Objects cho tác vụ ghi (CreateAuctionCommand...)
│   │   └── response/           # Output Response DTOs
│   └── mapper/                 # MapStruct Mappers (Domain Model <-> Application DTO)
│
├── infrastructure/
│   ├── persistence/
│   │   ├── entity/             # JPA Entities (@Entity, @Table - CHỈ dùng cho DB)
│   │   ├── repository/         # Spring Data JpaRepository (package-private, chỉ adapter được gọi)
│   │   ├── mapper/             # MapStruct Mappers (Domain Model <-> JPA Entity)
│   │   └── repository/impl/    # Adapter implements Domain Repository Port
│   ├── adapter/                # Adapter implements các port.out khác (gọi module khác / third-party)
│   ├── messaging/              # Event Listeners (WebSocket, TransactionalEventListener)
│   └── scheduler/              # Redis/Quartz/Scheduled Task Adapters
│
└── presentation/
    ├── rest/                   # @RestController (Chỉ inject port/in UseCase)
    └── dto/
        ├── request/            # Request DTOs có validation (@Valid, @NotNull...)
        └── response/           # Response DTOs (nếu có custom presentation)
```

---

## 5. VALUE OBJECTS & AGGREGATE ROOT PATTERNS

### 5.1. Aggregate Root & Domain Events
Mọi Aggregate Root chính (như [`Auction`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/modules/auction/domain/model/Auction.java)) **BẮT BUỘC** kế thừa [`AggregateRoot`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/shared/domain/model/AggregateRoot.java):
```java
// Trong Domain Model:
public void acceptBid(BigDecimal bidAmount, UUID bidderId) {
    // 1. Kiểm tra invariant
    ...
    // 2. Thay đổi trạng thái
    this.currentPrice = bidAmount;
    // 3. Tích lũy sự kiện
    addDomainEvent(new BidPlacedEvent(this.id, bidderId, bidAmount));
}

// Trong Application Service:
auction.acceptBid(request.getBidAmount(), user.id());
auctionRepository.save(auction);
// Pull toàn bộ events ra phát tán sau khi lưu thành công:
auction.pullDomainEvents().forEach(eventPublisher::publish);
```

### 5.2. Chống Primitive Obsession bằng Value Objects
* **`AuctionTimeWindow`** (`auction/domain/valueobject`): Gom `startTime` và `endTime`, tự validate `endTime > startTime`, cung cấp `isOpen()`, `isNearEnd()`, `extend()`.
* **`Money`** (`shared/domain/valueobject`): Đóng gói tiền tệ VND/ngoại tệ, tự động format, kiểm tra phép toán cùng loại tiền, tránh số âm bất hợp lệ.
* **`Email` & `PhoneNumber`** (`shared/domain/valueobject`): Tự động regex format, trim, lowercase và che thông tin (`mask()`).

---

## 6. SỰ KIỆN MIỀN & GIAO TIẾP GIỮA CÁC MODULE (CROSS-MODULE)

### 6.1. Hướng giao tiếp chuẩn
1. **Lấy dữ liệu đồng bộ (Sync Query/Command):** 
   - Module A định nghĩa `port.out` (ví dụ `AuctionCatalogPort`).
   - Module A tạo Adapter trong `infrastructure/adapter/` gọi vào `port.in` công khai của Module B (`ProductUseCase`).
   - Tuyệt đối **KHÔNG** import trực tiếp Repository, Entity hoặc `domain.*` của module khác (được kiểm tra bởi `ArchitectureBoundaryTest`).
2. **Tách biệt Domain Events & Integration Events:**
   - **Domain Events (`modules/{m}/domain/event/`):** Bất biến (Java `record`), phát sinh bên trong `AggregateRoot` và chỉ dùng trong phạm vi nội bộ module nguồn.
   - **Integration Events (`modules/{m}/application/event/`):** Implement [`IntegrationEvent`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/shared/application/event/IntegrationEvent.java) với `eventId` duy nhất (`UUID`), được chuyển đổi đồng bộ qua `*IntegrationEventBridge` tại module nguồn để phát tới module khác mà không rò rỉ lớp Domain.

### 6.2. Quy tắc bắt sự kiện tin cậy & Chống mất dữ liệu (Không dùng Transactional Outbox)
Các Listener liên module chạy bất đồng bộ qua [`ReliableIntegrationEventRunner`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/shared/infrastructure/event/ReliableIntegrationEventRunner.java) kết hợp `@Async("eventTaskExecutor")` và `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)`:
1. **Transaction Boundary (`AFTER_COMMIT`):** Chỉ chạy khi transaction gốc đã commit vào DB.
2. **Consumer Idempotency (`processed_events`):** Lưu nguyên tử cặp `(event_id, consumer_name)` trong cùng transaction `REQUIRES_NEW` của consumer để chặn xử lý trùng khi retry.
3. **Retry & Dead Letter Queue (`dead_letter_events`):** Tự động retry tối đa 3 lần (backoff `100ms`, `300ms`) và ghi vào bảng `dead_letter_events` kèm `correlation_id` nếu thất bại vĩnh viễn. `AsyncConfig` cài sẵn `AsyncUncaughtExceptionHandler` và `CallerRunsPolicy`.

### 6.3. Xử lý Đồng thời (Concurrency) & Toàn vẹn Schema
- Kết hợp **Pessimistic Write Lock (`FOR UPDATE`)** tại các điểm nóng (`Auction`, `AuctionRecord`, `Wallet`, `Transaction`, `Order`) với **Optimistic Locking (`@Version`)** trên `AuctionEntity`, `WalletEntity`, `OrderEntity` (kiểm tra tự động bởi `ArchitectureBoundaryTest`) và ánh xạ xung đột đồng thời sang **HTTP `409 Conflict`** (`CONCURRENCY_CONFLICT` / `DATA_CONFLICT`).
- Schema CSDL được quản lý bằng **Flyway migrations (`V1` → `V4`)** tại `src/main/resources/db/migration/`; môi trường Production khuyến nghị bật `FLYWAY_ENABLED=true` và `JPA_DDL_AUTO=validate`.

---

## 7. CẤU HÌNH BIẾN MÔI TRƯỜNG TẬP TRUNG (`@ConfigurationProperties`)

**CẤM:** Không dùng `@Value("${...}")` rải rác trong service, adapter hay config (được kiểm tra tự động bởi `ArchitectureBoundaryTest`).  
**BẮT BUỘC:** Nhóm cấu hình vào các record trong `config/properties/` có `@Validated`:
* [`JwtProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/JwtProperties.java): `jwt.*`
* [`CorsProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/CorsProperties.java): `app.cors.*`
* [`AppProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/AppProperties.java): `app.*` (deductScore, daysToExpire)
* [`CloudinaryProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/CloudinaryProperties.java): `cloudinary.*`
* [`MoMoProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/MoMoProperties.java): `momo.*`
* [`VNPayProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/VNPayProperties.java): `vnpay.*`
* [`FptKycProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/FptKycProperties.java): `app.fptai.*`
* [`FirebaseProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/FirebaseProperties.java): `app.firebase.*`
* [`SeedAdminProperties`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/properties/SeedAdminProperties.java): `app.seed.admin.*`

---

## 8. QUẢN LÝ VÒNG ĐỜI REQUEST, LOGGING & ĐO LƯỜNG ĐỘ TRỄ (OBSERVABILITY)

### 8.1. Phân định rõ Filter vs Interceptor
* **`CorrelationIdFilter`** (Servlet Filter, tầng sớm nhất): 
  - Đón đầu request ngay tại cửa vào Servlet container.
  - Sinh mã `X-Correlation-Id` và đưa vào SLF4J `MDC.put("correlationId", ...)`.
  - [`AsyncConfig`](file:///Users/macbookpro/Documents/Study/Java/Project/Auction/Backend/src/main/java/com/ecommerce/auctionplatform/config/AsyncConfig.java) cài đặt `TaskDecorator` để tự động sao chép & dọn dẹp `MDC` xuyên suốt các `@Async` listener threads, giúp mọi dòng log ở mọi tầng và cả `dead_letter_events` đều giữ nguyên `[%X{correlationId}]`.
* **`RequestTimingInterceptor`** (Spring MVC HandlerInterceptor):
  - `preHandle`: Bấm giờ nano giây khi request chạm đến Spring Controller.
  - `afterCompletion`: Tính tổng thời gian thực thi (`duration_ms`), tên handler (`AuctionController#placeBid`), HTTP status và correlation ID.
  - **Cảnh báo độ trễ:** Tự động in `WARN` nếu `duration_ms >= 1000ms` (1 giây) để phát hiện ngay các API bị nghẽn (bottleneck).

### 8.2. Đo lường Database Query & Phát hiện N+1
* Cấu hình trong `application.yaml` (mặc định tắt ở production, bật qua biến môi trường khi cần profile local/dev):
  - `spring.jpa.properties.hibernate.generate_statistics: ${HIBERNATE_GENERATE_STATISTICS:false}`
  - `logging.level.org.hibernate.stat: ${HIBERNATE_STAT_LOG_LEVEL:INFO}`
* Khi bật `HIBERNATE_GENERATE_STATISTICS=true` + `DEBUG`, hệ thống tự động đo thời gian chạy câu lệnh JDBC và đếm số lượng câu lệnh SQL sau mỗi phiên transaction để phát hiện lỗi N+1 query.

---

## 9. BẢNG TRẠNG THÁI HIỆN TẠI CỦA CÁC MODULE

| Module | Trạng thái kiến trúc | Ghi chú & Backlog tiếp theo |
| :--- | :--- | :--- |
| **`shared`** | ✅ **Chuẩn v3.0** | Đầy đủ: `Result`, `PaginatedResult`, `ProblemDetail` + i18n, `AggregateRoot`, VOs (`Money`, `Email`, `PhoneNumber`), `@CurrentUser`, `RequestTimingInterceptor`. |
| **`auction`** | ✅ **Chuẩn v3.0 (Gold Standard)** | `Auction extends AggregateRoot`, `domain/event`, `DomainException`, `DepositReservationPort` (DIP), `PaginatedResult`. |
| **`payment`** | ✅ **Chuẩn v3.0 cốt lõi** | Đã bỏ `APIResponse` & `PageImpl`, `Order`/`Wallet` kế thừa `AggregateRoot`, `domain/event`, `MoMoProperties`/`VNPayProperties`. *(Backlog tùy chọn: áp dụng sâu `Money` VO & sổ cái ledger)*. |
| **`identity`** | ✅ **Chuẩn v3.0 cốt lõi** | Đã bỏ `APIResponse`, `User extends AggregateRoot`, `domain/event`, `PaginatedResult`, `JwtProperties`/`FptKycProperties`/`SeedAdminProperties`. *(Backlog tùy chọn: áp dụng sâu `Email`/`PhoneNumber` VO)*. |
| **`product`** | ✅ **Chuẩn v3.0 cốt lõi** | Đã bỏ `APIResponse`, `Product extends AggregateRoot`, `CloudinaryProperties`. |
| **`notification`**| ✅ **Chuẩn v3.0 cốt lõi** | Đã bỏ `APIResponse` & `PageImpl`, chuẩn hóa `PaginatedResult`, Listeners chạy `@Async` + `AFTER_COMMIT`. |
| **`dispute`** | ✅ **Chuẩn v3.0 cốt lõi** | Đã bỏ `APIResponse`, `Dispute extends AggregateRoot`, `DomainException`, `AppProperties`. |

---

## 10. AI SELF-CHECKLIST KHI SINH MÃ (BẮT BUỘC KIỂM TRA TRƯỚC KHI TRẢ LỜI)

Mỗi khi AI tạo mới hoặc chỉnh sửa file code trong Backend:
- [ ] **Controller:** Có dùng `APIResponse` không? (Nếu có $\rightarrow$ **SAI**. Phải bỏ ngay, trả về DTO trực tiếp hoặc `PaginatedResult`).
- [ ] **Controller:** Có inject thẳng Service không? (Phải inject `port/in/*UseCase` interface).
- [ ] **Domain Model:** Có annotation của JPA (`@Entity`, `@Table`) hoặc Spring (`@Component`) không? (Nếu có $\rightarrow$ **SAI**).
- [ ] **Domain Model:** Có kế thừa `AggregateRoot` không? Có tích lũy event qua `addDomainEvent` không?
- [ ] **Pagination:** Có dùng `PageQuery`/`PageResult` cũ không? (Phải dùng `PaginationRequest`/`PaginatedResult` 1-based).
- [ ] **Cross-module:** Có giữ object entity của module khác không? (Chỉ được giữ `UUID` ID).
- [ ] **Listener:** Có dùng `@Async("eventTaskExecutor")` + `@TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)` cho các tác vụ phụ không?
- [ ] **Build:** Đã chạy `mvn clean compile -DskipTests` và đạt **`BUILD SUCCESS`** chưa?

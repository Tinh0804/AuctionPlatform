# Bộ Tài liệu Đặc tả Hệ thống Module hóa — Auction Platform

> **Mã tài liệu:** `DOC-INDEX`  
> **Dự án:** Auction Platform — Nền tảng Đấu giá Trực tuyến & Ký quỹ Escrow  
> **Loại hệ thống:** Standalone Web Application (Ứng dụng độc lập — KHÔNG PHẢI SaaS multi-tenant)  
> **Phiên bản đặc tả:** `v1.0 (To-Be Target Specification)`  
> **Ngày cập nhật:** `2026-12-13`  
> **Mục đích:** Single Source of Truth cho System Architecture, Business Analysis, chuẩn hóa/tái thiết kế mã nguồn và làm nguồn tri thức chuẩn hóa để tải lên **NotebookLM**.

---

## 1. Giới thiệu & Hướng dẫn sử dụng (NotebookLM-Ready)

Bộ tài liệu này đặc tả đầy đủ nghiệp vụ, phân quyền, kiến trúc, dữ liệu và ràng buộc phi chức năng của hệ thống **Auction Platform** theo hướng **Module hóa (Modular System Specifications)** và góc nhìn **chuẩn mục tiêu hoàn chỉnh (To-Be)**.

Mỗi tài liệu được thiết kế độc lập, tự chứa metadata và sử dụng hệ thống định danh thống nhất toàn bộ dự án để phục vụ tra cứu chéo (cả cho con người, AI Coding Agents và NotebookLM):

| Tiền tố mã | Ý nghĩa | Nơi định nghĩa chuẩn (Single Source of Truth) |
| :--- | :--- | :--- |
| `MOD-01` .. `MOD-07` | Mã phân hệ nghiệp vụ | [README.md](./README.md) & từng file `01`..`07` |
| `BR-01` .. `BR-24` | Quy tắc nghiệp vụ cốt lõi (Business Rules) | [00-tong-quan.md](./00-tong-quan.md) |
| `NFR-01` .. `NFR-12` | Yêu cầu phi chức năng (Non-Functional Requirements) | [00-tong-quan.md](./00-tong-quan.md) |
| `PERM-*` / `resource:action` | Khóa phân quyền RBAC | [rbac.md](./rbac.md) |
| `US-xx` | User Stories theo từng module | Các file module con `01`..`07` |
| `UC-xx` | Use Cases chi tiết (DTO, Validation, UI) | Các file module con `01`..`07` |
| `FR-xx` | Tiêu chí nghiệm thu chức năng (Acceptance Criteria) | Các file module con `01`..`07` |
| `ADR-xx` | Quyết định kiến trúc & nhật ký rà soát | [_REVIEW-NOTES.md](./_REVIEW-NOTES.md) |

---

## 2. Danh mục Tài liệu Đặc tả (Master Index)

| # | File tài liệu | Phạm vi & Nội dung chính | Trạng thái |
| :---: | :--- | :--- | :---: |
| 0 | [README.md](./README.md) | Trang chỉ mục Master, bản đồ module, vai trò và 10 Nguyên tắc thiết kế cốt lõi. | **Đã hoàn thành (Đợt 1)** |
| 1 | [00-tong-quan.md](./00-tong-quan.md) | Kiến trúc tổng quan (Modular Monolith + Hexagonal/DDD), Glossary, 4 Luồng nghiệp vụ E2E, bảng `BR-01`..`BR-24`, `NFR-01`..`NFR-12` và chuẩn hiển thị dữ liệu. | **Đã hoàn thành (Đợt 1)** |
| 2 | [rbac.md](./rbac.md) | Single Source of Truth về phân quyền: Ma trận `Role × Permission Keys` và quy tắc kiểm soát sở hữu tài nguyên (Ownership Guards). | **Đã hoàn thành (Đợt 2)** |
| 3 | [_REVIEW-NOTES.md](./_REVIEW-NOTES.md) | Nhật ký rà soát, ghi vết các quyết định thiết kế To-Be và lý do chuẩn hóa so với phiên bản trước. | **Đã hoàn thành (Đợt 2)** |
| 4 | [01-auth-identity.md](./01-auth-identity.md) | **MOD-01:** Đăng nhập/Đăng ký (Local & OAuth2 Google/Facebook), JWT/Refresh/Blacklist, Hồ sơ cá nhân, Sổ địa chỉ, eKYC (FPT.AI), Điểm uy tín & Quản trị người dùng. | **Đã hoàn thành (Đợt 2)** |
| 5 | [02-catalog-product.md](./02-catalog-product.md) | **MOD-02:** Quản lý Danh mục sản phẩm (Category CRUD + ảnh), Tài sản đấu giá (`Product`, `Image`) và kiểm duyệt nội dung gắn với phiên đấu giá. | **Đã hoàn thành (Đợt 2)** |
| 6 | [03-auction-bidding.md](./03-auction-bidding.md) | **MOD-03:** Tạo & duyệt phiên (`>= 50M`), `reservePrice`, `buyNowPrice`, Đặt giá realtime & ký quỹ cọc, Anti-Snipe, Đóng phiên 2 lớp (Redis + DB Sweep), Top 3 & Đôn hạng Standby. | **Đã hoàn thành (Đợt 2)** |
| 7 | [04-wallet-payment-escrow.md](./04-wallet-payment-escrow.md) | **MOD-04:** Ví điện tử (`available`/`frozen`, PIN 6 số), Nạp/Rút VNPay & MoMo (Idempotent), Sổ cái `Transaction` (`balance_after`), Đơn hàng & Escrow, Đánh giá 1–5 sao, Phí nền tảng 5%. | **Đã hoàn thành (Đợt 2)** |
| 8 | [05-dispute-resolution.md](./05-dispute-resolution.md) | **MOD-05:** Mở khiếu nại đơn hàng (hạn 7 ngày, tối đa 5 ảnh bằng chứng), Khoá Escrow sang `DISPUTED`, Admin phân xử `BUYER_WIN` / `SELLER_WIN` & phạt điểm uy tín. | **Đã hoàn thành (Đợt 2)** |
| 9 | [06-notification-realtime.md](./06-notification-realtime.md) | **MOD-06:** Thông báo In-App & Realtime WebSocket/STOMP (`AFTER_COMMIT`), danh mục sự kiện nghiệp vụ, quản lý trạng thái đọc & Admin broadcast. | **Đã hoàn thành (Đợt 2)** |
| 10 | [07-analytics-audit-log.md](./07-analytics-audit-log.md) | **MOD-07:** Dashboard thống kê tổng quan & biểu đồ doanh thu phí nền tảng (tuần/tháng/năm), Hệ thống Audit Log tập trung truy vết toàn hệ thống. | **Đã hoàn thành (Đợt 2)** |

---

## 3. Bản đồ Module & Vai trò Người dùng

### 3.1. Vai trò Người dùng (Roles)

Hệ thống vận hành theo mô hình ứng dụng độc lập với 3 vai trò cốt lõi (trong đó `USER` đảm nhiệm linh hoạt vai trò Người mua/Đấu giá và Người bán khi đạt điều kiện xác thực):

| Vai trò | Mã hệ thống | Mô tả phạm vi |
| :--- | :--- | :--- |
| **Khách vãng lai** | `GUEST` | Xem trang chủ, danh mục, danh sách/chi tiết phiên đấu giá công khai, lịch sử đặt giá ẩn danh cơ bản; đăng ký hoặc đăng nhập. |
| **Người dùng (Bidder / Buyer)** | `USER` | Quản lý hồ sơ, địa chỉ, ví điện tử, nạp/rút tiền, tham gia đặt giá (ký quỹ cọc), thanh toán đơn thắng đấu giá, xác nhận nhận hàng, đánh giá người bán và mở khiếu nại. |
| **Người bán đã xác thực** | `USER` *(Verified Seller)* | `USER` thỏa mãn điều kiện bán hàng (`>= 18` tuổi, eKYC `VERIFIED`, điểm uy tín `>= 50`): đăng bán tài sản, tạo phiên đấu giá, cập nhật thông tin vận đơn và nhận giải ngân sau khấu trừ phí nền tảng. |
| **Quản trị viên** | `ADMIN` | Toàn quyền vận hành nền tảng: quản trị tài khoản/ví/eKYC, quản lý danh mục, duyệt/sửa/huỷ phiên đấu giá, can thiệp đơn hàng, phân xử khiếu nại, gửi thông báo hệ thống, xem Dashboard doanh thu và tra cứu Audit Log. |

### 3.2. Ánh xạ 7 Module nghiệp vụ ↔ Bounded Contexts

| Mã Module | File đặc tả | Bounded Context (Backend) | Tác nhân chính |
| :--- | :--- | :--- | :--- |
| `MOD-01` | `01-auth-identity.md` | `identity` | `GUEST`, `USER`, `ADMIN` |
| `MOD-02` | `02-catalog-product.md` | `product` | `GUEST`, `USER` (Seller), `ADMIN` |
| `MOD-03` | `03-auction-bidding.md` | `auction` | `GUEST`, `USER` (Bidder/Seller), `ADMIN` |
| `MOD-04` | `04-wallet-payment-escrow.md` | `payment` | `USER` (Buyer/Seller), `ADMIN`, Payment Gateways |
| `MOD-05` | `05-dispute-resolution.md` | `dispute` | `USER` (Buyer/Seller), `ADMIN` |
| `MOD-06` | `06-notification-realtime.md` | `notification` | `USER`, `ADMIN`, System Scheduler/Events |
| `MOD-07` | `07-analytics-audit-log.md` | `auction` (Stats) + `audit` (To-Be) | `ADMIN`, System |

---

## 4. Nguyên tắc Thiết kế Cốt lõi (Core Design Principles — To-Be)

Mọi thiết kế API, cơ sở dữ liệu và logic nghiệp vụ trong bộ tài liệu này **bắt buộc** tuân thủ 10 nguyên tắc sau:

### Nguyên tắc 1 — Không Xóa Cứng (Zero Hard-Delete)
- Tuyệt đối **không dùng `DELETE` vật lý** trên các thực thể nghiệp vụ (`users`, `accounts`, `categories`, `products`, `auctions`, `bids`, `auction_records`, `wallets`, `transactions`, `orders`, `disputes`, `notifications`, `audit_logs`).
- Mọi thao tác xóa/gỡ bỏ phải chuyển sang **Soft-Delete** thông qua cột `deleted_at` (timestamp), `deleted_by` (UUID) hoặc chuyển trạng thái vòng đời hợp lệ (`CANCELLED`, `INACTIVE`, `ARCHIVED`) nhằm bảo toàn lịch sử tài chính, đối soát tranh chấp và tính toàn vẹn khóa ngoại.

### Nguyên tắc 2 — Bảo mật Xác thực, Mật khẩu & PIN Tài chính
- Mật khẩu tài khoản và **mã PIN 6 chữ số của Ví** phải được băm một chiều bằng thuật toán thích ứng **BCrypt** (không lưu dạng plain-text, không log dưới bất kỳ hình thức nào).
- Cơ chế phiên sử dụng **Access Token (JWT)** thời hạn ngắn (60 phút) kết hợp **Refresh Token** có cơ chế thu hồi/xoay vòng qua **Redis Token Blacklist** khi đăng xuất hoặc bị khoá tài khoản.
- Áp dụng **Rate Limiting** trên các endpoint nhạy cảm: đăng nhập, đăng ký, đặt giá (`placeBid`), yêu cầu nạp/rút tiền và xác thực eKYC.
- Kết nối WebSocket/STOMP trên các kênh cá nhân (`/user/queue/**`, `/topic/notifications/{userId}`) bắt buộc xác thực JWT khi `CONNECT` và kiểm tra quyền `SUBSCRIBE`.

### Nguyên tắc 3 — Validation Đa tầng & Bảo vệ Domain Invariants
- **Tầng Presentation:** Kiểm tra định dạng, bắt buộc, độ dài, phạm vi giá trị bằng Bean Validation (`@NotNull`, `@Positive`, `@Size`, regex số điện thoại/PIN).
- **Tầng Domain:** Mọi thay đổi trạng thái của `AggregateRoot` (`Auction`, `Wallet`, `Order`, `User`, `Dispute`) đều phải đi qua phương thức hành vi tường minh (không dùng raw public setter); vi phạm bất biến nghiệp vụ sẽ ném `DomainException(DomainErrorCode)`.

### Nguyên tắc 4 — Chuẩn hóa Hợp đồng API & Xử lý Lỗi RFC 9457
- **Thành công:** Trả về trực tiếp DTO (`200 OK`, `201 Created`, `204 No Content`), không bọc wrapper thừa. Danh sách phân trang bắt buộc trả về `PaginatedResult<T>` theo chuẩn **1-based page index** (`items` + `meta`).
- **Lỗi:** Mọi lỗi từ Validation, Domain, Auth đến System đều trả về định dạng chuẩn **RFC 9457 (`ProblemDetail`)** kèm mã lỗi nghiệp vụ (`code`), mã truy vết (`correlation_id` đồng bộ header `X-Correlation-Id`) và thông điệp đa ngôn ngữ (`Accept-Language: vi | en`).

### Nguyên tắc 5 — Toàn vẹn Đồng thời (Concurrency) & Tính Lũy đẳng (Idempotency)
- Mọi thao tác nhạy cảm cạnh tranh dữ liệu phải sử dụng **Pessimistic Write Lock (`SELECT ... FOR UPDATE`)** trong cùng database transaction: đặt giá và đóng phiên (`Auction`), xử lý hết hạn thanh toán (`AuctionRecord`), cập nhật số dư (`Wallet`), xử lý callback cổng thanh toán (`Transaction`), thanh toán/giải ngân/huỷ/phân xử đơn hàng (`Order`).
- Callback từ cổng thanh toán (VNPay/MoMo) phải đảm bảo **idempotent** theo trạng thái `PENDING` và ràng buộc **Unique Index** trên `(gateway_provider, gateway_tx_id)` để triệt tiêu nguy cơ cộng tiền 2 lần (double-credit).

### Nguyên tắc 6 — Sổ cái Minh bạch (Ledger) & Tách bạch Tiền Ký quỹ (Escrow)
- Ví người dùng tách bạch hai số dư: `available_balance` (khả dụng) và `frozen_balance` (đang tạm giữ cọc đấu giá, yêu cầu rút tiền chờ duyệt hoặc tiền Escrow chờ giao hàng).
- Mọi biến động tiền tệ đều phải sinh bản ghi `Transaction` bất biến ghi rõ `type`, `amount`, `balance_after`, `reference_type`, `reference_id`.
- Phí nền tảng (`platform_fee`, mặc định `5%` giá trị đơn thắng) được khấu trừ thống nhất trong mọi nhánh hoàn tất đơn hàng (xác nhận giao hàng, hoàn tất kèm đánh giá, hoặc Admin phân xử `SELLER_WIN`) và hạch toán về **Ví Admin hệ thống tập trung**, không bao giờ cộng vào ví cá nhân của nhân sự thao tác.

### Nguyên tắc 7 — Kiến trúc Modular Monolith & Giao tiếp Phi vòng lặp (Acyclic DAG)
- Hệ thống tuân thủ **Clean DDD + Hexagonal Architecture (Ports & Adapters)**: tầng Domain hoàn toàn thuần Java, không phụ thuộc framework.
- Giao tiếp giữa các Bounded Contexts tuân theo đồ thị có hướng không chu trình (DAG) thông qua **Driven Port/Adapter** (truy vấn đồng bộ) hoặc **Domain Events** xử lý sau khi commit thành công (`@TransactionalEventListener(phase = AFTER_COMMIT)`).
- Thông báo WebSocket chỉ được phát tới client sau `AFTER_COMMIT` để tránh tình trạng hiển thị dữ liệu "ma" khi transaction rollback.

### Nguyên tắc 8 — Độ tin cậy Lập lịch Hai lớp (Dual-Layer Scheduling)
- **Redis Keyspace Expiration** chỉ đóng vai trò lớp tăng tốc thời gian thực cho các mốc: kích hoạt phiên (`startTime`), đóng phiên (`endTime` — tự động reschedule khi Anti-Snipe gia hạn) và hết hạn thanh toán (`expiryTime`).
- **Database Periodic Sweeper** (chạy định kỳ mỗi 15 giây + quét khởi động khi ứng dụng sẵn sàng) là nguồn sự thật đảm bảo 100% phiên đấu giá và hạn thanh toán vẫn được xử lý đúng hạn ngay cả khi Redis khởi động lại hoặc mất sự kiện.

### Nguyên tắc 9 — Phân quyền Tối thiểu (Least Privilege) & Kiểm soát Sở hữu
- Mọi endpoint đều khai báo rõ Permission Key trong [rbac.md](./rbac.md).
- Mọi thao tác trên tài nguyên cá nhân (ví, đơn hàng, địa chỉ, thông báo, khiếu nại, cập nhật vận đơn) phải kiểm tra **quyền sở hữu (`buyerId`, `sellerId`, `userId`)** ở tầng Application/Domain bên cạnh kiểm tra Role.

### Nguyên tắc 10 — Truy vết Toàn diện (End-to-End Auditability)
- Mọi yêu cầu HTTP đều mang `X-Correlation-Id` xuyên suốt log ứng dụng và phản hồi lỗi.
- Toàn bộ thay đổi trọng yếu (duyệt/huỷ phiên, khoá/mở ví, override eKYC, can thiệp đơn hàng, phân xử khiếu nại, thay đổi cấu hình) phải được lưu vào hệ thống **Audit Log tập trung** (chi tiết tại `07-analytics-audit-log.md`) song song với `Transaction` ledger và `ReputationHistory`.

---

## 5. Quy chuẩn Cấu trúc 6 Mục cho từng File Module Con (`01` → `07`)

Tất cả các file đặc tả module con trong thư mục `docs/specs/` đều thống nhất bố cục 6 phần:

1. **Header Metadata:** Mã module, Tên module, Bounded Context, Phiên bản, Trạng thái.
2. **Mục 1 — Tổng quan & Phạm vi nghiệp vụ:** Mục tiêu, tính năng chính (In-Scope/Out-of-Scope), ranh giới & sự kiện giao tiếp với module khác.
3. **Mục 2 — Ma trận phân quyền RBAC của module:** Trích xuất các Permission Keys liên quan từ [rbac.md](./rbac.md).
4. **Mục 3 — Nội dung đặc tả chi tiết:** Bảng User Stories (`US-xx`), Bảng Use Cases (`UC-xx`), Phân tích chi tiết từng UC (Endpoint, DTO, Validation, Error Codes, UI/UX), và Tiêu chí nghiệm thu chức năng (`FR-xx`).
5. **Mục 4 — Danh mục Quy tắc nghiệp vụ áp dụng:** Bảng tra cứu chéo các mã `BR-xx` từ [00-tong-quan.md](./00-tong-quan.md).
6. **Mục 5 & 6 — Ràng buộc Phi chức năng, Audit Log & Liên kết Điều hướng Giao diện:** NFR đặc thù, bảng sự kiện ghi Audit Log, bản đồ route Frontend và liên kết chéo tài liệu.

# Module 03 — Phiên Đấu giá, Đặt giá Realtime & Xếp hạng

> **Mã module:** `MOD-03`  
> **Tên module:** Auction Lifecycle, Realtime Bidding, Anti-Snipe & Ranking Settlement  
> **Bounded Context:** `auction` (`com.ecommerce.auctionplatform.modules.auction`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Điều phối toàn bộ vòng đời phiên đấu giá theo kiến trúc **Rich Domain Model (`Auction` AggregateRoot)** và lập lịch 2 lớp (**Redis TTL + DB Periodic Sweeper 15s**): từ khởi tạo, phê duyệt, kích hoạt, đặt giá đồng thời kèm ký quỹ cọc, gia hạn Anti-Snipe, chốt mua ngay (`buyNowPrice`), kiểm tra giá sàn (`reservePrice`), đóng phiên, xếp hạng Top 3 (`AuctionRecord`), tới tịch thu cọc và đôn hạng người dự bị (`Standby Promotion`).

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Khởi tạo phiên đấu giá cho Seller đủ chuẩn (`BR-05`), phân luồng duyệt tự động `< 50M` vs chờ Admin `>= 50M` (`BR-07`).
  - Duyệt công khai danh sách phiên (`PaginatedResult` 1-based), xem chi tiết phiên và lịch sử các lượt đặt giá.
  - Đặt giá đồng thời có khoá bi quan `PESSIMISTIC_WRITE`, chặn tự đặt đè (`ALREADY_LEADING`), chặn chủ phiên (`CANNOT_BID_OWN_AUCTION`), khoá cọc lần đầu (`MOD-04`), reset cờ `isWinning` duy nhất, gia hạn Anti-Snipe (`5` phút cuối) + dời lịch Redis, và chốt ngay khi chạm `buyNowPrice`.
  - Đóng phiên đúng hạn (Redis TTL + DB Sweep `15s`), kiểm tra `reservePrice`, tạo Top 3 `AuctionRecord` (Rank 1 `PENDING_PAYMENT` 48h, Rank 2–3 `LOSE`), tính `platformFee`.
  - Xử lý hết hạn thanh toán (khoá `AuctionRecord`), tịch thu cọc (`-20` điểm uy tín), huỷ đơn chưa thanh toán của người bỏ cọc và đôn Rank 2/3 lên làm người thắng mới.
  - Quản trị phiên của Admin (duyệt, sửa trước giờ chạy, soft-delete phiên không chạy).
- **Out-of-Scope:**
  - Trực tiếp trừ/cộng ví (uỷ thác qua `DepositReservationPort` và các sự kiện tới `MOD-04`).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Gọi đồng bộ | `MOD-01`, `MOD-02` | `AuctionUserPort`, `AuctionCatalogPort` | Xác minh Seller `BR-05`, lấy tên Bidder, tạo/sửa/duyệt `Product`. |
| Gọi đồng bộ | `MOD-04` (`Payment`) | `DepositReservationPort` | Khoá cọc ngay tại giao dịch đặt giá đầu tiên (`BR-10`). |
| Phát sự kiện | `MOD-04`, `MOD-06`, `MOD-01` | `BidPlacedEvent`, `AuctionEndedEvent`, `AuctionFailedEvent`, `DepositForfeitedEvent`, `WinnerPromotedEvent`, `AuctionRecordAbandonedEvent` (`AFTER_COMMIT`) | Push WebSocket `NEW_BID`, tạo/huỷ `Order`, hoàn/tịch thu cọc, trừ uy tín `-20`, gửi thông báo cho Winner/Standby. |
| Cung cấp Port | `MOD-04` | `AuctionSettlementUseCase` | Cho phép `MOD-04` đọc `AuctionRecordSummary`, đánh dấu `WIN` khi thanh toán thành công hoặc `REFUNDED` khi hoàn cọc. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `auction:read_public` | Xem danh sách & chi tiết phiên công khai | ✓ | ✓ | ✓ | ✓ |
| `auction:read_bids` | Xem lịch sử đặt giá | ✓ | ✓ | ✓ | ✓ |
| `auction:create` | Tạo phiên đấu giá mới | ✗ | ✗ | ✓ (`BR-05`) | ✗ |
| `auction:bid` | Đặt giá vào phiên `ACTIVE` (khác chủ phiên) | ✗ | ✓ | ✓ | ✗ |
| `auction:ws_subscribe_room` | Theo dõi giá realtime phòng đấu giá | ✓ | ✓ | ✓ | ✓ |
| `admin_auction:read_all` | Xem tất cả phiên gồm `PENDING`/`CANCELLED`/`FAILED` | ✗ | ✗ | ✗ | ✓ |
| `admin_auction:review` | Duyệt (`APPROVED`) / từ chối (`CANCELLED`) phiên `PENDING` | ✗ | ✗ | ✗ | ✓ |
| `admin_auction:update` | Cập nhật thông tin phiên chưa diễn ra | ✗ | ✗ | ✗ | ✓ |
| `admin_auction:soft_delete` | Huỷ / Soft-delete phiên không hoạt động (`BR-08`) | ✗ | ✗ | ✗ | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-09** | Verified Seller | Tạo phiên đấu giá với giá khởi điểm, bước giá, tiền cọc, giá sàn (`reservePrice`), giá mua ngay (`buyNowPrice`) và Anti-Snipe | Mở bán tài sản đúng kỳ vọng giá và bảo vệ phiên khỏi bị cướp giá giây cuối. |
| **US-10** | Khách / Bidder | Tìm kiếm, lọc phiên theo trạng thái/danh mục, xem chi tiết sản phẩm, bảng giá và đồng hồ đếm ngược realtime | Theo dõi sát diễn biến giá trước khi quyết định tham gia. |
| **US-11** | Bidder | Đặt giá hợp lệ (ký quỹ cọc ở lần đầu) hoặc đặt mức Mua ngay (`buyNowPrice`) | Giành quyền mua tài sản hoặc chốt thắng ngay lập tức. |
| **US-12** | Hệ thống (Scheduler) | Tự động kích hoạt phiên khi đến `startTime`, đóng phiên khi qua `endTime`, và xử lý Rank 1 quá hạn 48h để đôn Rank 2 | Đảm bảo không phiên nào bị treo ngay cả khi dịch vụ cache/Redis gặp sự cố. |
| **US-13** | Admin | Phê duyệt các phiên giá trị cao (`>= 50M`), sửa thông tin trước giờ chạy hoặc soft-delete phiên vi phạm | Kiểm soát chất lượng và an toàn rủi ro trên sàn. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-03.1** | Tạo phiên đấu giá | `USER_SELLER` | Submit form `/auctions/create` | Validate `BR-05`, `BR-06` → tạo Product & Images (`MOD-02`) → phân nhánh `APPROVED`/`PENDING` (`BR-07`) → lập lịch Redis nếu `APPROVED`. |
| **UC-03.2** | Xem danh sách & Chi tiết phiên | `GUEST`, `USER`, `ADMIN` | Truy cập `/auctions`, `/auctions/:id` | Lọc theo `status`, `categoryId`, sắp xếp 1-based → batch fetch Product/Images (`NFR-02`) → trả `PaginatedResult` / `AuctionDetailResponse`. |
| **UC-03.3** | Đặt giá realtime (`placeBid`) | `USER` | Bấm Đặt giá tại `/auctions/:id` | Khoá `Auction` (`FOR UPDATE`) → kiểm tra `BR-09`, `BR-10` → khoá cọc lần đầu → `auction.acceptBid` (Anti-Snipe `BR-12`) → clear `isWinning` cũ (`BR-11`) → lưu `Bid(isWinning=true)` → nếu `>= buyNowPrice` thì chốt ngay (`BR-13`), ngược lại dời TTL Redis nếu gia hạn → phát `BidPlacedEvent`. |
| **UC-03.4** | Kích hoạt & Đóng phiên tự động (2 lớp) | System (`Redis TTL` & `DB Sweep 15s`) | Tới `startTime` / `endTime` | Sweep mỗi `15s` + Redis listener → khoá `Auction` (`FOR UPDATE`) → kiểm tra lại thời gian thực → nếu 0 bid hoặc `< reservePrice` thì `FAILED` & hoàn cọc; ngược lại tính `platformFee = 5%`, `CLOSED`, lập Top 3 `AuctionRecord` (`48h`), phát `AuctionEndedEvent`. |
| **UC-03.5** | Xử lý quá hạn thanh toán & Đôn hạng | System (`Redis TTL` & `DB Sweep 15s`) | Quá `48h` `PENDING_PAYMENT` | Khoá `AuctionRecord` (`FOR UPDATE`) → đổi `CANCELLED` → phát `AuctionRecordAbandonedEvent` (huỷ `Order`) + `DepositForfeitedEvent` (tịch thu cọc + `-20` uy tín) → đôn `LOSE` rank nhỏ nhất lên `PENDING_PAYMENT` (+48h) + phát `WinnerPromotedEvent`; hết người → `FAILED`. |
| **UC-03.6** | Quản trị phiên đấu giá | `ADMIN` | Thao tác tại `/admin/auctions` | Xem toàn bộ phiên → duyệt (`APPROVED` → lập lịch) / từ chối (`CANCELLED`), sửa trước giờ mở (`BR-08`), soft-delete (`BR-23`). |

### 3.3. Phân tích Chi tiết các Use Case Trọng tâm

#### UC-03.1 — Tạo phiên đấu giá (`POST /auctions/create-auction`)
- **Request (`multipart/form-data` — `AuctionCreationRequest`):**
  - `name`, `description`, `origin`, `categoryId`, `condition`, `relistId` (tùy chọn khi đăng lại phiên thất bại)
  - `startPrice`, `stepPrice`, `depositAmount` (mặc định `0`), `reservePrice` (tùy chọn), `buyNowPrice` (tùy chọn)
  - `startTime`, `endTime` (ISO-8601), `autoExtend` (Boolean), `extendMinutes` (Integer), `files` (`MultipartFile[]`)
- **Response (`201 Created` — `AuctionCreationResponse`):** `{ "auctionId": "...", "message": "Auction created successfully" }`.
- **Xử lý lỗi:** `USER_UNDERAGE` (403), `UNVERIFIED_USER` (403), `LOW_REPUTATION` (403), `CATEGORY_NOT_FOUND` (404), `BAD_REQUEST` (400).

#### UC-03.3 — Đặt giá (`POST /auctions/{id}/bid`)
- **Request DTO (`BidRequest`):** `{ "bidAmount": 12500000 }` (hỗ trợ alias `bid_amount`).
- **Response DTO (`200 OK` — `BidResponse`):** `{ "id", "auctionId", "bidderId", "bidderName", "bidAmount", "bidTime", "isWinning", "triggeredExtend", "newEndTime" }`.
- **Trình tự khoá & bất biến bắt buộc:**
  1. `findByIdWithLock(auctionId)` (`PESSIMISTIC_WRITE`) để tuần tự hoá mọi lượt đặt giá và đóng phiên trên cùng 1 phiên.
  2. Chặn chủ phiên (`CANNOT_BID_OWN_AUCTION`) và chặn người đang giữ giá cao nhất (`ALREADY_LEADING`).
  3. Nếu `depositAmount > 0` và chưa có `AuctionRegistration`, gọi `depositReservationPort.reserveDeposit(...)` (sẽ ném `WALLET_FROZEN` hoặc `INSUFFICIENT_BALANCE` nếu ví không đủ điều kiện).
  4. `auction.acceptBid(bidAmount, userId, appProperties.antiSnipeWindowMinutes())`:
     - Hỗ trợ chuẩn hoá legacy `EXTENDED -> ACTIVE` để không chặn lượt đặt tiếp theo.
     - Nếu `bidAmount >= buyNowPrice`: chấp nhận giá với điều kiện `bidAmount > currentPrice`, không kích hoạt Anti-Snipe, chuyển thẳng sang chốt phiên (`settleAuctionBids`).
     - Nếu không phải Buy Now và còn `<= antiSnipeWindowMinutes` (5 phút): kéo dài `endTime` thêm `extendMinutes` và gọi `schedulePort.scheduleClosure(auctionId, newEndTime)`.
  5. Gọi `bidRepository.clearWinningFlag(auctionId)` trước khi lưu `Bid` mới (`isWinning = true`).
  6. Phát `BidPlacedEvent` → `WebSocketEventListener` (`AFTER_COMMIT`) đẩy payload `NEW_BID` lên `/topic/auction/{auctionId}`.

#### UC-03.4 & UC-03.5 — Lập lịch 2 Lớp & Đóng phiên / Đôn hạng
- **Lớp 1 (Tăng tốc):** Redis key expiration lắng nghe qua `RedisKeyExpirationListener` (`auction:activate:{id}`, `auction:close:{id}`, `payment:expire:{recordId}`).
- **Lớp 2 (Nguồn sự thật):** `AuctionLifecycleScheduler` chạy `@Scheduled(fixedDelay = 15000)` gọi `processAllStuckEntities()`, dùng truy vấn `CAST(status AS String) = :status` tìm mọi phiên `APPROVED` quá `startTime`, `ACTIVE`/`EXTENDED` quá `endTime`, và `AuctionRecord` `PENDING_PAYMENT` quá `expiryTime`.
- **Guard chống đóng sớm:** Nếu key Redis cũ (trước khi gia hạn Anti-Snipe) kích hoạt `closeAuction` khi `now < auction.endTime`, hàm tự động dời lịch Redis sang `endTime` mới và thoát an toàn.

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-10:** Khi 2 người cùng đặt giá đồng thời hoặc đặt giá sát giờ đóng, `PESSIMISTIC_WRITE` đảm bảo giá luôn tăng tuần tự và không nhận bid sau khi đã chốt.
- **FR-11:** Khi `autoExtend = true` và đặt giá trong 5 phút cuối, `endTime` được cộng thêm `extendMinutes`, trạng thái vẫn giữ `ACTIVE`, và Redis closure key được dời sang `newEndTime`.
- **FR-12:** Người đang dẫn đầu đặt giá tiếp nhận lỗi `ALREADY_LEADING` (HTTP 400); tại mọi thời điểm chỉ có tối đa 1 `Bid` mang `isWinning = true`.
- **FR-13:** Khi hết giờ mà `highestBid < reservePrice`, phiên chuyển `FAILED` và hoàn cọc 100% người chơi; khi bid `>= buyNowPrice`, phiên chốt `CLOSED` ngay lập tức và tạo đơn hàng cho người mua.
- **FR-14:** Ngay cả khi Redis tắt/mất key, DB Sweeper vẫn đóng phiên và kích hoạt đôn hạng Rank 2/3 trong vòng `<= 15 giây` sau hạn.
- **FR-15:** Khi Rank 1 quá hạn `48h`, `Order` cũ bị huỷ, cọc bị tịch thu, điểm uy tín giảm `20`, và Rank 2 nhận thông báo đôn hạng kèm `Order` mới.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-03` |
| :--- | :--- | :--- |
| [BR-05](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Điều kiện mở phiên Seller | Bắt buộc trước `createAuction` |
| [BR-06](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Ràng buộc giá & thời gian | `startPrice`, `stepPrice`, `reservePrice`, `buyNowPrice`, `timeWindow` |
| [BR-07](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Ngưỡng duyệt `< 50M` | Quyết định `APPROVED` hay `PENDING` |
| [BR-08](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Giới hạn sửa & xóa phiên | Bảo vệ phiên đang `ACTIVE`/`CLOSED` |
| [BR-09](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Chặn chủ phiên & tự bid đè | Kiểm tra đầu tiên trong `placeBid` |
| [BR-10](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Bước giá & Ký quỹ cọc | `acceptBid` + `reserveDeposit` |
| [BR-11](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Duy nhất cờ `isWinning` | `clearWinningFlag` trước khi lưu bid mới |
| [BR-12](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Anti-Snipe & Reschedule | Gia hạn `endTime` + cập nhật Redis TTL |
| [BR-13](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Buy Now & Reserve Price | Chốt ngay hoặc đánh `FAILED` khi dưới sàn |
| [BR-14](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Đóng phiên, Top 3 & Đôn hạng 48h | `closeAuction`, `handlePaymentExpiry`, DB Sweeper |
| [BR-22](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Phát tán sau commit | WebSocket `NEW_BID` và domain events |
| [BR-23](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Soft-Delete | `DELETE /admin/auctions/{id}` |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- P95 `placeBid` `<= 500ms` (`NFR-01`); Rate Limit chống spam bid (`NFR-06`).
- Batch fetch sản phẩm/ảnh/đếm lượt bid cho `GET /auctions` (`NFR-02`).
- Độ trễ DB Sweeper tối đa `15 giây` (`NFR-04`); khoá bi quan `PESSIMISTIC_WRITE` chống race condition (`NFR-03`).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu cần lưu |
| :--- | :---: | :--- |
| `AUCTION_REVIEWED` | `ADMIN` | `auctionId`, `status`: `PENDING → APPROVED/CANCELLED` |
| `AUCTION_UPDATED_BY_ADMIN` | `ADMIN` | Snapshot giá/thời gian trước & sau |
| `AUCTION_SOFT_DELETED` | `ADMIN` | `auctionId`, `deleted_at`, `deleted_by` |
| `AUCTION_CLOSED_SETTLED` | System | `auctionId`, `finalPrice`, `platformFee`, `winnerId`, trạng thái cuối |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò |
| :--- | :--- | :--- |
| `/`, `/auctions` | Trang chủ & Danh sách phiên đấu giá | `GUEST`, `USER`, `ADMIN` |
| `/auctions/:id` | Chi tiết phiên, đồng hồ đếm ngược, đặt giá & bảng giá WebSocket | `GUEST`, `USER`, `ADMIN` |
| `/auctions/create` | Mở phiên đấu giá (hỗ trợ `?relist_id=` khi đấu lại) | `USER_SELLER` |
| `/admin/auctions` | Duyệt, sửa (`AdminEditAuctionModal`) & soft-delete phiên | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Quyền đặt giá & quản trị phiên
- [04-wallet-payment-escrow.md](./04-wallet-payment-escrow.md) — Ký quỹ cọc & thanh toán đơn hàng sau khi phiên đóng
- [06-notification-realtime.md](./06-notification-realtime.md) — WebSocket `NEW_BID` & thông báo trúng thưởng

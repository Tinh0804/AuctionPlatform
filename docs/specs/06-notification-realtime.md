# Module 06 — Thông báo In-App & Realtime WebSocket

> **Mã module:** `MOD-06`  
> **Tên module:** In-App Notifications & Realtime WebSocket (STOMP)  
> **Bounded Context:** `notification` (`com.ecommerce.auctionplatform.modules.notification`) & Realtime Adapter (`auction`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Đảm bảo người dùng nhận được phản hồi tức thì (realtime) về diễn biến đặt giá trong phòng đấu giá và các thông báo nghiệp vụ quan trọng (trúng đấu giá, được đôn hạng thanh toán, đơn hoàn tất giải ngân, kết quả khiếu nại, eKYC, thông báo quản trị) một cách chính xác **chỉ sau khi dữ liệu đã commit thành công (`AFTER_COMMIT`)**.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Lưu trữ hộp thư thông báo cá nhân (`Notification`: `type`, `title`, `content`, `referenceType`, `referenceId`, `isRead`, `deletedAt`).
  - Lắng nghe Domain Events (`AFTER_COMMIT`) để tạo thông báo tự động cho sự kiện `AUCTION_WON`, `AUCTION_PROMOTED`, `ORDER_COMPLETED`, `USER_VERIFIED`, `DISPUTE_OPENED`, `DISPUTE_RESOLVED`.
  - Đẩy thông báo realtime qua STOMP/WebSocket lên kênh cá nhân `/topic/notifications/{userId}` (bắt buộc JWT xác thực `CONNECT`/`SUBSCRIBE` trong To-Be) và đẩy cập nhật giá `NEW_BID` lên kênh phòng `/topic/auction/{auctionId}`.
  - Đọc thông báo, đếm số chưa đọc (`unreadCount`), đánh dấu đã đọc (`read` / `read-all`), soft-delete thông báo.
  - Tính năng Admin gửi thông báo thủ công cho 1 user cụ thể, theo nhóm Role, hoặc broadcast toàn sàn.
  - Định tuyến thông minh khi người dùng bấm "Xem chi tiết →" trên chuông thông báo (`MainLayout` điều hướng đúng tới `/profile/orders`, `/auctions/create?relist_id=...`, `/profile/support`...).
- **Out-of-Scope:**
  - Kênh gửi Email/SMS marketing bên ngoài (có thể mở rộng adapter sau theo Event-Driven).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Lắng nghe sự kiện | `MOD-01`, `MOD-03`, `MOD-04` | `@TransactionalEventListener(AFTER_COMMIT)` + `@Async` | Tiếp nhận `UserVerifiedEvent`, `AuctionEndedEvent`, `WinnerPromotedEvent`, `AuctionFailedEvent`, `OrderCompletedEvent` để gửi thông báo không nghẽn luồng chính. |
| Cung cấp Port | `MOD-05` (`Dispute`) | `NotificationUseCase` (`DisputeNotificationPort`) | Gửi thông báo mở và kết thúc tranh chấp. |
| WebSocket Broker | Client SPA (`useStomp.js`) | STOMP `/ws` (`/topic/auction/{id}`, `/topic/notifications/{userId}`) | Cập nhật giá mới & chuông thông báo ngay trên trình duyệt mà không cần F5. |
| Phát sự kiện | `MOD-07` (`Audit Log`) | `AuditEvent` | Ghi nhận lệnh Admin gửi thông báo broadcast / cá nhân. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `auction:ws_subscribe_room` | Subscribe cập nhật giá phòng đấu giá | ✓ | ✓ | ✓ | ✓ |
| `notification:read_self` | Xem thông báo & đánh dấu đã đọc của mình | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `notification:ws_subscribe_self` | Subscribe kênh thông báo cá nhân (có xác thực JWT) | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `notification:soft_delete_self` | Soft-delete thông báo của bản thân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `admin_notification:manage` | Xem toàn bộ & gửi thông báo theo user / role / broadcast | ✗ | ✗ | ✗ | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-22** | Bidder / Khách | Nhận ngay biến động giá mới & thời gian gia hạn Anti-Snipe ngay trên màn hình đấu giá | Ra quyết định đặt giá kịp thời không bị trễ thông tin. |
| **US-23** | Người dùng | Nhận thông báo In-App realtime khi trúng phiên, được đôn hạng thanh toán, nhận tiền bán hàng hay có tranh chấp | Phản ứng kịp thời (đặc biệt hạn thanh toán 48h) và chuyển hướng đúng màn hình xử lý. |
| **US-24** | Người dùng | Xem danh sách, lọc số lượng chưa đọc, đánh dấu đã đọc hoặc xóa gọn thông báo | Quản lý hộp thư cá nhân gọn gàng. |
| **US-25** | Admin | Gửi thông báo bảo trì/cảnh báo tới 1 user, nhóm quyền hoặc toàn bộ người dùng | Giao tiếp vận hành nhanh chóng trên nền tảng. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-06.1** | Phát & Nhận Realtime phòng đấu giá (`NEW_BID`) | System → All Subscribers | Sau khi `placeBid` commit (`AFTER_COMMIT`) | `WebSocketEventListener` gửi `NEW_BID` (`auctionId`, `bidderId`, `bidAmount`, `newEndTime`, `occurredOn`) vào `/topic/auction/{auctionId}`. |
| **UC-06.2** | Sinh thông báo nghiệp vụ tự động | System → `USER` | Sự kiện `AUCTION_WON`, `AUCTION_PROMOTED`, `ORDER_COMPLETED`, `USER_VERIFIED`, `DISPUTE_*` (`AFTER_COMMIT`) | Tạo bản ghi `Notification` trong DB → đẩy realtime qua STOMP `/topic/notifications/{userId}` nếu user đang online. |
| **UC-06.3** | Đọc & Đánh dấu Đã đọc / Soft-Delete | `USER`, `ADMIN` | Mở chuông thông báo / bấm Xem chi tiết | Gọi `GET /notifications/my` → kiểm tra sở hữu (`notification.userId == currentUserId`) → cập nhật `isRead = true` hoặc `deleted_at` (`BR-23`) → điều hướng FE theo `type`. |
| **UC-06.4** | Admin Gửi & Quản lý Thông báo | `ADMIN` | Thao tác tại `/admin/notifications` | Gửi cho `userId`, theo `roleName`, hoặc broadcast toàn bộ tài khoản đang active → lưu DB & push WebSocket từng người nhận → ghi Audit Log. |

### 3.3. Phân tích Chi tiết Use Case Trọng tâm

#### Danh mục Loại Thông báo & Điều hướng Frontend (`type` ↔ Route)

| `type` | Tiêu đề mẫu | `referenceType` | Điều hướng Frontend khi click (`MainLayout`) |
| :--- | :--- | :---: | :--- |
| `AUCTION_WON` | "Bạn đã trúng đấu giá!" | `AUCTION` | `/profile/orders` (hiển thị đơn `PENDING_PAYMENT` & nút Thanh toán) |
| `AUCTION_PROMOTED` | "Bạn được đôn lên thành người thắng!" | `AUCTION` | `/profile/orders` (nhắc hạn `48h` mới) |
| `AUCTION_FAILED` | "Phiên đấu giá kết thúc không thành công" | `AUCTION` | `/auctions/create?relist_id={referenceId}` |
| `ORDER_COMPLETED` | "Đơn hàng hoàn thành ★" | `ORDER` | `/profile/orders` (Tab Đơn bán) |
| `DISPUTE_OPENED` | "Đơn hàng bị khiếu nại" | `DISPUTE` | `/profile/support` (User) / `/admin/disputes` (Admin) |
| `DISPUTE_RESOLVED` | "Kết quả khiếu nại: Thắng/Thua" | `DISPUTE` | `/profile/support` |
| `USER_VERIFIED` | "Xác thực eKYC thành công" | `USER` | `/auctions/create` |
| `SYSTEM` / Admin Broadcast | Nội dung quản trị tùy chỉnh | `SYSTEM` | `/profile` |

#### Endpoints REST & WebSocket Channels
- **User REST APIs:**
  - `GET /notifications/my` → `List<NotificationResponse> { id, type, title, message, referenceType, referenceId, isRead, createdAt }`
  - `POST /notifications/{id}/read` → `200 OK` / `204 No Content`
- **Admin REST APIs (`/admin/notifications`):**
  - `GET /admin/notifications?page=1&limit=15`, `GET /admin/notifications/my`, `GET /admin/notifications/unread-count`
  - `POST /admin/notifications/send` (`AdminSendNotificationRequest`: `{ userId, roleName, title, content, type }`)
  - `PUT /admin/notifications/{id}/read`, `PUT /admin/notifications/read-all`
  - `DELETE /admin/notifications/{id}` (Soft-Delete `BR-23`)
- **WebSocket / STOMP Endpoints (To-Be):**
  - Handshake: `/ws` (hạn chế `allowedOriginPatterns` theo `app.cors.allowed-origins`, không mở `*` bừa bãi trên Production).
  - Public Room Topic: `/topic/auction/{auctionId}` (cập nhật giá `NEW_BID`).
  - Authenticated Private Topic: `/topic/notifications/{userId}` (yêu cầu Bearer JWT hợp lệ trong STOMP `CONNECT` header và đối soát `jwtUserId == userId` khi `SUBSCRIBE`).

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-25:** Nếu giao dịch `placeBid` hoặc `handlePaymentExpiry` bị rollback giữa chừng, WebSocket tuyệt đối không được phát sự kiện `NEW_BID` hay thông báo giả ra client (`BR-22`).
- **FR-26:** Người dùng A không thể đọc, đánh dấu đã đọc, soft-delete hoặc subscribe kênh STOMP `/topic/notifications/{userB}` của người dùng B (`FORBIDDEN` / từ chối subscribe).
- **FR-27:** Bấm vào thông báo `AUCTION_WON` hoặc `AUCTION_PROMOTED` trên chuông thông báo điều hướng chính xác sang `/profile/orders` (không trỏ sang URL `/invoices/...` lỗi thời).
- **FR-28:** Admin gửi thông báo với `userId = null` và `roleName = null` phát tán tới toàn bộ tài khoản đang hoạt động và cập nhật `unreadCount` realtime.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-06` |
| :--- | :--- | :--- |
| [BR-22](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Phát tán Sự kiện & Thông báo sau Commit | Bắt buộc `@TransactionalEventListener(AFTER_COMMIT)` cho mọi thông báo & WebSocket |
| [BR-23](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Không Xóa Cứng (Soft-Delete) | `DELETE /admin/notifications/{id}` đánh dấu `deleted_at` |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Audit Log | Ghi vết các đợt gửi thông báo diện rộng của Admin |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- Độ trễ đẩy thông báo `NEW_BID` qua WebSocket `<= 1 giây` (`NFR-01`).
- Xử lý listener thông báo bất đồng bộ qua executor riêng (`@Async("eventTaskExecutor")`) để không làm chậm HTTP response của `placeBid` hoặc `closeAuction`.
- Bảo mật STOMP: bắt buộc xác thực JWT cho kênh cá nhân và giới hạn CORS Origin theo danh sách cho phép (`NFR-05`); khi scale ngang nhiều instance Backend, nâng cấp broker từ in-memory sang Redis Pub/Sub relay hoặc External Broker (RabbitMQ).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu cần lưu |
| :--- | :---: | :--- |
| `ADMIN_NOTIFICATION_SENT` | `ADMIN` | `targetType` (`USER`/`ROLE`/`BROADCAST`), `targetId`, `title`, số lượng người nhận |
| `NOTIFICATION_SOFT_DELETED` | `USER` / `ADMIN` | `notificationId`, `deleted_at`, `deleted_by` |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Vị trí UI / URL | Thành phần | Vai trò |
| :--- | :--- | :--- |
| Thanh Header (`MainLayout.jsx`) | Chuông thông báo + badge `unreadCount` + dropdown điều hướng | `USER`, `ADMIN` |
| `/auctions/:id` | Subscription WebSocket `/topic/auction/{id}` cập nhật giá trực tiếp | `GUEST`, `USER`, `ADMIN` |
| `/admin/notifications` | Soạn gửi thông báo broadcast / theo user / quản lý lịch sử gửi | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Quyền thông báo & bảo mật WebSocket
- [03-auction-bidding.md](./03-auction-bidding.md) — Nguồn phát sự kiện đặt giá & kết thúc phiên
- [05-dispute-resolution.md](./05-dispute-resolution.md) — Thông báo tranh chấp

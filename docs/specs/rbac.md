# Ma trận Phân quyền Tập trung — RBAC (Single Source of Truth)

> **Mã tài liệu:** `DOC-RBAC`  
> **Phạm vi:** Toàn bộ 7 module nghiệp vụ (`MOD-01` → `MOD-07`) của Auction Platform  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [_REVIEW-NOTES.md](./_REVIEW-NOTES.md)

---

## 1. Mô hình Phân quyền Tổng thể

Hệ thống áp dụng mô hình **RBAC kết hợp kiểm soát điều kiện & sở hữu tài nguyên (Attribute & Ownership-based Guards)** ở tầng Application/Domain:

1. **Tầng 1 — Authentication & Role Check (`SecurityConfig` + `@PreAuthorize`):**
   - `GUEST`: Không cần JWT. Chỉ được phép truy cập các endpoint Public (Auth, Public Catalog, Public Auction Browse, Payment Gateway IPN/Callback có xác thực chữ ký).
   - `USER`: Đã xác thực JWT hợp lệ (`isActive = true`, token không nằm trong Redis Blacklist).
   - `USER (Verified Seller)`: Tài khoản mang Role `USER` đồng thời thỏa **3 điều kiện bán hàng (`BR-05`)**: `age >= 18`, `verificationStatus == VERIFIED`, `reputationScore >= 50`.
   - `ADMIN`: Tài khoản mang Role `ADMIN` và token hợp lệ.
2. **Tầng 2 — Resource Ownership & Contextual Guards:**
   - Ngay cả khi mang Role `USER`, hệ thống bắt buộc đối soát ID người gọi (`currentProfileId`) với chủ sở hữu bản ghi (`userId`, `buyerId`, `sellerId`, `claimantId`) trước khi trả về dữ liệu nhạy cảm hoặc thực thi thay đổi trạng thái.

---

## 2. Danh mục Vai trò (Role Definitions)

| Mã Role | Tên hiển thị | Đối tượng áp dụng | Cơ chế nhận diện |
| :--- | :--- | :--- | :--- |
| `GUEST` | Khách vãng lai | Người dùng chưa đăng nhập | Request không chứa Bearer JWT hoặc public routes |
| `USER` | Người dùng chuẩn (Bidder / Buyer) | Toàn bộ khách hàng sau khi đăng ký / OAuth2 | Claim `scope: ROLE_USER` trong JWT |
| `USER_SELLER` | Người bán đã xác thực *(Dynamic Claim/State)* | `USER` thỏa `BR-05` (18+, eKYC `VERIFIED`, uy tín `>= 50`) | Kiểm tra trực tiếp từ Entity `User` tại Application layer |
| `ADMIN` | Quản trị viên nền tảng | Quản trị viên vận hành hệ thống | Claim `scope: ROLE_ADMIN` trong JWT |

---

## 3. Ma trận Role × Permission Keys (`MOD-01` → `MOD-07`)

> Quy ước ký hiệu: **✓** = Được phép vô điều kiện vai trò · **✓ (Owner)** = Chỉ được phép trên tài nguyên thuộc sở hữu của chính mình · **✓ (Verified)** = Yêu cầu đạt chuẩn `BR-05` · **✓ (Signature)** = Không dùng JWT nhưng bắt buộc chữ ký HMAC/SHA256 hợp lệ từ cổng thanh toán · **✗** = Bị từ chối (`401 Unauthorized` hoặc `403 Forbidden`).

### 3.1. `MOD-01` — Identity, Auth, eKYC & Quản trị Người dùng

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `auth:register` | Đăng ký tài khoản mới | ✓ | ✗ | ✗ | ✗ | `POST /auth/register` |
| `auth:login` | Đăng nhập Local / OAuth2 / Refresh token | ✓ | ✓ | ✓ | ✓ | `POST /auth/login`, `/refresh`, `/oauth2/external-login` |
| `auth:logout` | Đăng xuất & đưa JWT vào Redis Blacklist | ✗ | ✓ | ✓ | ✓ | `POST /auth/logout` |
| `profile:read_self` | Xem thông tin hồ sơ & ví của bản thân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `GET /users/my-info` |
| `profile:update_self` | Cập nhật thông tin, avatar, SĐT | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `PUT /users/my-info`, `POST /avatar`, `/phone` |
| `address:manage_self` | Thêm, sửa, soft-delete sổ địa chỉ cá nhân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `POST/PUT/DELETE /users/my-info/addresses/**` |
| `ekyc:submit` | Nộp ảnh CCCD thực hiện eKYC (Rate Limited) | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ | `POST /ekyc/verify` |
| `admin_user:read_all` | Tìm kiếm & xem danh sách người dùng (1-based) | ✗ | ✗ | ✗ | ✓ | `GET /admin/users`, `GET /admin/users/{id}` |
| `admin_user:update` | Chỉnh sửa thông tin người dùng | ✗ | ✗ | ✗ | ✓ | `PUT /admin/users/{id}` |
| `admin_user:toggle_active` | Khoá / Mở khoá hoạt động tài khoản | ✗ | ✗ | ✗ | ✓ | `PUT /admin/users/{id}/toggle-active` |
| `admin_user:verify_override` | Duyệt / Từ chối thủ công trạng thái eKYC | ✗ | ✗ | ✗ | ✓ | `PUT /admin/users/{id}/verification` |
| `admin_user:soft_delete` | Vô hiệu hoá / Soft-delete tài khoản người dùng | ✗ | ✗ | ✗ | ✓ | `DELETE /admin/users/{id}` |

### 3.2. `MOD-02` — Catalog & Product

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `category:read_public` | Xem danh sách danh mục đang hoạt động | ✓ | ✓ | ✓ | ✓ | `GET /auctions/categories` |
| `category:create` | Tạo danh mục mới kèm ảnh đại diện | ✗ | ✗ | ✗ | ✓ | `POST /admin/categories` |
| `category:update` | Cập nhật tên, mô tả, ảnh danh mục | ✗ | ✗ | ✗ | ✓ | `PUT /admin/categories/{id}` |
| `category:soft_delete` | Soft-delete danh mục không còn sử dụng | ✗ | ✗ | ✗ | ✓ | `DELETE /admin/categories/{id}` |
| `product:create` | Tạo tài sản đấu giá kèm hình ảnh | ✗ | ✗ | ✓ | ✓ | *(Qua luồng `POST /auctions/create-auction`)* |
| `product:update` | Cập nhật thông tin sản phẩm trước khi phiên mở | ✗ | ✗ | ✓ (Owner) | ✓ | `PUT /admin/auctions/{id}` |

### 3.3. `MOD-03` — Auction & Bidding

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `auction:read_public` | Xem danh sách & chi tiết phiên đấu giá công khai | ✓ | ✓ | ✓ | ✓ | `GET /auctions`, `GET /auctions/{id}` |
| `auction:read_bids` | Xem lịch sử đặt giá (ẩn danh tên đầy đủ với Guest) | ✓ | ✓ | ✓ | ✓ | `GET /auctions/{id}/bids` |
| `auction:create` | Mở phiên đấu giá mới | ✗ | ✗ | ✓ (Verified) | ✗ | `POST /auctions/create-auction` |
| `auction:bid` | Đặt giá vào phiên `ACTIVE` (không phải chủ phiên) | ✗ | ✓ | ✓ | ✗ | `POST /auctions/{id}/bid` |
| `auction:ws_subscribe_room` | Theo dõi giá realtime phòng đấu giá `/topic/auction/{id}` | ✓ | ✓ | ✓ | ✓ | `STOMP SUBSCRIBE /topic/auction/{id}` |
| `admin_auction:read_all` | Xem mọi phiên gồm `PENDING`/`CANCELLED`/`FAILED` | ✗ | ✗ | ✗ | ✓ | `GET /admin/auctions` |
| `admin_auction:review` | Phê duyệt (`APPROVED`) hoặc từ chối (`CANCELLED`) | ✗ | ✗ | ✗ | ✓ | `PUT /admin/auctions/{id}/status` |
| `admin_auction:update` | Sửa thông tin phiên chưa chạy (`BR-08`) | ✗ | ✗ | ✗ | ✓ | `PUT /admin/auctions/{id}` |
| `admin_auction:soft_delete` | Huỷ / Soft-delete phiên không hoạt động (`BR-08`) | ✗ | ✗ | ✗ | ✓ | `DELETE /admin/auctions/{id}` |

### 3.4. `MOD-04` — Wallet, Payment Gateway, Order & Escrow

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `wallet:setup_pin` | Thiết lập / đổi mã PIN 6 chữ số | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `POST /wallets/pin/setup` |
| `wallet:deposit` | Yêu cầu nạp tiền ví qua MoMo / VNPay | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ | `POST /wallets/deposit/request` |
| `wallet:withdraw` | Tạo yêu cầu rút tiền về tài khoản ngân hàng | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ | `POST /wallets/withdraw` |
| `wallet:read_history` | Xem lịch sử giao dịch & `balance_after` của bản thân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `GET /wallets/history` |
| `payment:gateway_callback` | Nhận IPN/Callback từ VNPay / MoMo | ✓ (Signature) | ✓ (Signature) | ✓ (Signature) | ✓ (Signature) | `POST /payments/momo/callback`, `GET /payments/vnpay/callback` |
| `order:read_self` | Xem danh sách đơn mua, đơn bán & chi tiết đơn liên quan | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ | `GET /orders/me/purchases`, `/me/sales`, `GET /orders/{orderId}` |
| `order:pay` | Thanh toán đơn thắng đấu giá (Ví + PIN hoặc Gateway) | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ | `POST /orders/{orderId}/initiate-payment`, `/pay` |
| `order:update_shipping` | Cập nhật mã vận đơn & chuyển trạng thái `SHIPPING` | ✗ | ✗ | ✓ (Seller) | ✗ | `POST /orders/{orderId}/shipping` |
| `order:confirm_complete` | Xác nhận nhận hàng / Hoàn tất kèm đánh giá 1–5 sao | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ | `POST /orders/{orderId}/confirm-delivery`, `/complete` |
| `admin_wallet:toggle_status` | Khoá (`FROZEN`) / Mở khoá (`ACTIVE`) ví người dùng | ✗ | ✗ | ✗ | ✓ | `PUT /admin/users/{id}/wallet/toggle-status` |
| `admin_order:read_all` | Tra cứu danh sách & chi tiết mọi đơn hàng | ✗ | ✗ | ✗ | ✓ | `GET /admin/orders`, `GET /admin/orders/{id}` |
| `admin_order:cancel_refund` | Huỷ đơn & tự động hoàn tiền Escrow về Buyer (`BR-19`) | ✗ | ✗ | ✗ | ✓ | `POST /admin/orders/{id}/cancel` |
| `admin_order:force_pay` | Xác nhận thanh toán cưỡng bức (đối soát thủ công) | ✗ | ✗ | ✗ | ✓ | `POST /admin/orders/{id}/pay` |

### 3.5. `MOD-05` — Dispute Resolution

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `dispute:create` | Mở khiếu nại đơn hàng (Buyer trong vòng 7 ngày) | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ | `POST /disputes` |
| `dispute:read_self` | Xem danh sách & chi tiết khiếu nại của mình | ✗ | ✓ (Party) | ✓ (Party) | ✗ | `GET /disputes/me`, `GET /disputes/{id}` |
| `admin_dispute:read_all` | Xem toàn bộ danh sách & chi tiết tranh chấp | ✗ | ✗ | ✗ | ✓ | `GET /admin/disputes`, `GET /admin/disputes/{id}` |
| `admin_dispute:resolve` | Phân xử kết quả `BUYER_WIN` / `SELLER_WIN` | ✗ | ✗ | ✗ | ✓ | `POST /admin/disputes/{id}/resolve` |

### 3.6. `MOD-06` — Notification & Realtime

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `notification:read_self` | Xem thông báo, số chưa đọc & đánh dấu đã đọc của mình | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `GET /notifications/my`, `POST /notifications/{id}/read` |
| `notification:ws_subscribe_self` | Subscribe kênh thông báo cá nhân `/topic/notifications/{userId}` | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `STOMP SUBSCRIBE /topic/notifications/{userId}` |
| `notification:soft_delete_self` | Soft-delete thông báo cá nhân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `DELETE /notifications/{id}` |
| `admin_notification:manage` | Xem toàn bộ, gửi broadcast toàn hệ thống hoặc theo user | ✗ | ✗ | ✗ | ✓ | `GET /admin/notifications`, `POST /admin/notifications/send` |

### 3.7. `MOD-07` — Analytics & Audit Log

| Permission Key | Mô tả quyền | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` | Endpoint đại diện |
| :--- | :--- | :---: | :---: | :---: | :---: | :--- |
| `admin_stats:read` | Xem dashboard KPI & biểu đồ doanh thu phí nền tảng | ✗ | ✗ | ✗ | ✓ | `GET /admin/stats/overview` |
| `audit_log:read_all` | Tra cứu, lọc & xuất nhật ký Audit Log toàn hệ thống | ✗ | ✗ | ✗ | ✓ | `GET /admin/audit-logs`, `GET /admin/audit-logs/{id}` |
| `audit_log:read_self` | Xem nhật ký bảo mật cá nhân (lịch sử đăng nhập, đổi PIN) | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) | `GET /users/my-info/security-logs` |

---

## 4. Quy tắc Kiểm soát Sở hữu & Guard Bắt buộc (Resource Guards)

| Tài nguyên | Điều kiện kiểm tra bắt buộc (To-Be) | Mã lỗi khi vi phạm |
| :--- | :--- | :--- |
| `Auction` (Đặt giá) | `auction.userId != currentUserId` (`BR-09`) | `CANNOT_BID_OWN_AUCTION` (400) |
| `Auction` (Đặt giá) | `highestBidderId != currentUserId` (`BR-09`) | `ALREADY_LEADING` (400) |
| `Order` (Xem chi tiết) | `order.buyerId == currentUserId OR order.sellerId == currentUserId` | `UNAUTHORIZED` / `FORBIDDEN` (403) |
| `Order` (Thanh toán / Xác nhận nhận / Đánh giá) | `order.buyerId == currentUserId` | `FORBIDDEN` (403) |
| `Order` (Cập nhật vận đơn) | `order.sellerId == currentUserId` | `FORBIDDEN` (403) |
| `Dispute` (Tạo khiếu nại) | `order.buyerId == currentUserId` | `FORBIDDEN` (403) |
| `Dispute` (Xem chi tiết User) | `dispute.claimantId == currentUserId OR order.sellerId == currentUserId` | `FORBIDDEN` (403) |
| `Notification` (Đánh dấu đọc / Xoá) | `notification.userId == currentUserId` | `FORBIDDEN` (403) |
| `Address` (Sửa / Xoá) | `address.userId == currentUserId` | `FORBIDDEN` (403) |
| `STOMP /topic/notifications/{userId}` | `jwtSubjectProfileId == pathUserId OR Role == ADMIN` | Đóng khung STOMP / `AccessDenied` |

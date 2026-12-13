# Module 04 — Ví Điện tử, Cổng thanh toán, Đơn hàng & Ký quỹ Escrow

> **Mã module:** `MOD-04`  
> **Tên module:** Wallet, Payment Gateways (VNPay/MoMo), Order & Escrow Settlement  
> **Bounded Context:** `payment` (`com.ecommerce.auctionplatform.modules.payment`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Đảm bảo tính chính xác tuyệt đối, an toàn đồng thời (`Concurrency`) và minh bạch kế toán (`Ledger`) cho mọi dòng tiền trong hệ thống: ví khả dụng/tạm giữ (`Wallet`), PIN 6 số, nạp/rút qua VNPay & MoMo (lũy đẳng chống double-credit), tạo và thanh toán đơn thắng đấu giá, ký quỹ Escrow cho Seller, giao hàng, đánh giá 1–5 sao, khấu trừ phí nền tảng 5% về Ví Admin hệ thống và phân xử/can thiệp dòng tiền.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Tự động tạo `Wallet` khi đăng ký, thiết lập mã PIN 6 số (xác thực Firebase + BCrypt).
  - Nạp tiền qua VNPay/MoMo (`createPayment`), xử lý IPN/Callback có khoá `FOR UPDATE` + Unique Index `(gateway_provider, gateway_tx_id)` + `balance_after`.
  - Yêu cầu rút tiền về ngân hàng (`WITHDRAWAL` — tạm khoá `available → frozen`, che số tài khoản), khoá/mở khoá ví (`ACTIVE` / `FROZEN`).
  - Lịch sử giao dịch sổ cái (`Transaction` với `balance_after` cho mọi biến động).
  - Vòng đời `Order` (`PENDING_PAYMENT` → `PAID` → `SHIPPING` → `COMPLETED` / `DISPUTED` / `CANCELLED`), tạo đơn idempotent khi thắng/đôn hạng và tự động huỷ đơn khi bỏ cọc.
  - Thanh toán đơn thắng đấu giá bằng Ví (+ PIN) hoặc Cổng thanh toán (chỉ thanh toán phần `totalAmount - depositAmount`), ký quỹ `totalAmount` vào `frozen_balance` của Seller (`ESCROW_HOLD`).
  - Xác nhận giao hàng / Hoàn tất kèm đánh giá 1–5 sao: khấu trừ thống nhất `platformFee` (`5%`) về **Ví Admin hệ thống** và giải ngân `netAmount` cho Seller.
  - Quản trị đơn hàng của `ADMIN`: xem toàn bộ, force-pay, huỷ đơn kèm tự động hoàn tiền Escrow từ ví Seller về ví Buyer (`BR-19`).
- **Out-of-Scope:**
  - Logic xếp hạng thắng thua & gia hạn phiên (thuộc `MOD-03`).
  - Quy trình nộp bằng chứng và biểu mẫu mở khiếu nại (thuộc `MOD-05`; `MOD-04` thực thi các tác vụ hạch toán `settleBuyerWin`/`settleSellerWin` cho `MOD-05`).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Gọi đồng bộ | `MOD-01`, `MOD-03` | `UserPort`, `AuctionQueryPort` | Tìm Ví Admin hệ thống, cộng/trừ điểm uy tín khi đánh giá, tra cứu `AuctionRecordView`, đánh dấu `WIN`/`REFUNDED`. |
| Lắng nghe sự kiện | `MOD-01`, `MOD-03` | `UserRegisteredEvent`, `AuctionEndedEvent`, `AuctionFailedEvent`, `WinnerPromotedEvent`, `DepositForfeitedEvent`, `AuctionRecordAbandonedEvent` | Khởi tạo ví, tạo/huỷ đơn, hoàn cọc người thua hoặc phiên `FAILED`, tịch thu cọc bỏ cuộc. |
| Hiện thực Port | `MOD-03`, `MOD-05` | `DepositReservationPort`, `PaymentDisputeUseCase` | Khoá cọc khi đặt giá, hoàn/giải ngân tiền khi phân xử tranh chấp. |
| Phát sự kiện | `MOD-06`, `MOD-07` | `OrderCompletedEvent`, `AuditEvent` | Thông báo Seller nhận tiền giải ngân, ghi Audit Log tài chính. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `wallet:setup_pin` | Thiết lập PIN ví 6 chữ số | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `wallet:deposit` | Tạo link nạp tiền ví (VNPay/MoMo) | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ |
| `wallet:withdraw` | Tạo yêu cầu rút tiền (`WITHDRAWAL`) | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ |
| `wallet:read_history` | Xem lịch sử giao dịch & `balance_after` | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `payment:gateway_callback` | Nhận IPN/Callback từ VNPay/MoMo | ✓ (Signature) | ✓ (Signature) | ✓ (Signature) | ✓ (Signature) |
| `order:read_self` | Xem đơn mua, đơn bán & chi tiết đơn của mình | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ |
| `order:pay` | Thanh toán đơn thắng đấu giá | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ |
| `order:update_shipping` | Cập nhật mã vận đơn | ✗ | ✗ | ✓ (Seller) | ✗ |
| `order:confirm_complete` | Xác nhận nhận hàng / Hoàn tất + đánh giá 1–5★ | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ |
| `admin_wallet:toggle_status` | Khoá (`FROZEN`) / Mở khoá ví người dùng | ✗ | ✗ | ✗ | ✓ |
| `admin_order:read_all` | Tra cứu mọi đơn hàng | ✗ | ✗ | ✗ | ✓ |
| `admin_order:cancel_refund` | Huỷ đơn & hoàn Escrow (`BR-19`) | ✗ | ✗ | ✗ | ✓ |
| `admin_order:force_pay` | Force-pay đơn `PENDING_PAYMENT` | ✗ | ✗ | ✗ | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-14** | User | Thiết lập mã PIN 6 số, nạp tiền qua VNPay/MoMo, rút tiền về ngân hàng và xem sổ giao dịch `balance_after` | Chủ động quản lý ngân sách đặt cọc và thanh toán an toàn. |
| **US-15** | Buyer | Thanh toán đơn hàng thắng đấu giá bằng Ví (nhập PIN) hoặc Cổng thanh toán (tự động trừ phần tiền đã đặt cọc) | Hoàn tất nghĩa vụ thanh toán trong hạn `48h` để không bị mất cọc. |
| **US-16** | Seller | Nhập mã vận đơn & đơn vị vận chuyển cho đơn `PAID` | Chứng minh đã giao hàng và kích hoạt trạng thái `SHIPPING`. |
| **US-17** | Buyer | Xác nhận đã nhận hàng hoặc đánh giá 1–5 sao để hoàn tất đơn | Giải phóng tiền Escrow cho Seller sau khi nghiệm thu sản phẩm hài lòng. |
| **US-18** | Admin | Khoá/mở khoá ví tài khoản nghi vấn, tra cứu đơn, hoặc huỷ đơn hàng kèm hoàn tiền Escrow | Bảo vệ an toàn dòng tiền hệ thống và hỗ trợ giải quyết sự cố. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-04.1** | Thiết lập PIN & Rút tiền | `USER` | `/profile/wallet`, `/profile/settings` | Setup PIN (verify Firebase + BCrypt 6 số) → Rút tiền: khoá `Wallet` (`FOR UPDATE`), kiểm tra không `FROZEN` (`BR-15`), `freezeBalance(amount)`, lưu `Transaction(PENDING, balance_after)` che 4 số cuối STK. |
| **UC-04.2** | Nạp tiền & Callback Gateway | `USER`, `Gateway` | Chọn VNPay/MoMo | Tạo `Transaction(PENDING)` + URL ký chữ ký → khi nhận Callback/IPN: xác thực chữ ký → khoá `Transaction` (`FOR UPDATE`) → kiểm tra `PENDING`, đối khớp số tiền, chặn trùng `(provider, gateway_tx_id)` (`BR-17`) → cộng ví hoặc kích hoạt `OrderPaymentSucceededEvent` → ghi `balance_after`. |
| **UC-04.3** | Thanh toán Đơn thắng đấu giá | `USER` (Buyer) | `/orders/:orderId/pay` | Khoá `Order` (`FOR UPDATE`), kiểm tra `Buyer` & `PENDING_PAYMENT` → tính `amountToPay = max(0, totalAmount - depositAmount)` → trừ ví (+ PIN & không `FROZEN`, `BR-16`) hoặc chuyển Gateway → trừ cọc `frozen` Buyer, cộng `totalAmount` vào `frozen` Seller (`ESCROW_HOLD`), `Order -> PAID`, `AuctionRecord -> WIN`. |
| **UC-04.4** | Giao hàng & Xác nhận / Đánh giá hoàn tất | `Seller`, `Buyer` | `/profile/orders` | Seller cập nhật vận đơn (`PAID -> SHIPPING`). Buyer xác nhận nhận hàng hoặc hoàn tất + đánh giá 1–5★ → khoá `Order` & `Wallet` → thu `platformFee` (5%) vào Ví Admin hệ thống + giải ngân `netAmount` cho Seller (`BR-18`) → `Order -> COMPLETED`, phát `OrderCompletedEvent`. |
| **UC-04.5** | Admin Huỷ đơn & Khoá ví | `ADMIN` | `/admin/orders`, `/admin/users` | Khoá/mở ví (`FROZEN`/`ACTIVE`). Khi huỷ đơn `PAID`/`SHIPPING`/`DISPUTED`: khoá `Order` & 2 `Wallet` → trừ `totalAmount` ở `frozen` Seller → cộng `available` Buyer (`DISPUTE_REFUND` + `balance_after`) → `Order -> CANCELLED` (`BR-19`). |

### 3.3. Phân tích Chi tiết các Use Case Trọng tâm

#### UC-04.1 — Thiết lập PIN & Yêu cầu Rút tiền
- **Setup PIN (`POST /wallets/pin/setup`):** `PinSetupRequest`: `{ "firebase_id_token": "...", "new_pin": "123456" }` (hỗ trợ đúng 6 chữ số `^\d{6}$`, lưu hash BCrypt).
- **Rút tiền (`POST /wallets/withdraw`):** `WithdrawRequest`: `{ "bank": "VCB", "account_number": "1234567890", "amount": 500000 }`.
  - Validation: `amount > 0`, ví không ở trạng thái `FROZEN` (`WALLET_FROZEN` 403), `availableBalance >= amount` (`INSUFFICIENT_BALANCE` 400).
  - Lưu `note` có dạng `"Rút tiền về VCB - ******7890"` (che giấu số tài khoản theo Quy chuẩn 6.3).

#### UC-04.2 — Callback Thanh toán Gateway (`POST /payments/momo/callback`, `GET /payments/vnpay/callback`)
- **Trình tự xử lý Idempotent (`BR-17`):**
  1. Xác thực chữ ký số (`HMAC-SHA256` / `HMAC-SHA512`) của Gateway. Nếu sai → trả `FAILED`, không đụng ví.
  2. Gọi `transactionRepository.findByIdForUpdate(transactionId)` (`PESSIMISTIC_WRITE`).
  3. Nếu `status != PENDING` → trả ngay trạng thái đã lưu (Idempotent return, không cộng tiền lần 2).
  4. Kiểm tra trùng `existsByGatewayProviderAndGatewayTxId(provider, externalTxId)` (đồng bộ với Partial Unique Index `ux_transactions_gateway_tx` dưới DB).
  5. Kiểm tra `callback.amount().compareTo(tx.getAmount()) == 0`; nếu lệch → đánh `FAILED`.
  6. Nếu `DEPOSIT` ví: khoá `Wallet` (`FOR UPDATE`), cộng `availableBalance`, ghi `balanceAfter`, lưu `Transaction(SUCCESS)`. Nếu thanh toán `ORDER`: phát `OrderPaymentSucceededEvent` để `OrderService` xử lý khoá đơn + Escrow hold.

#### UC-04.3 & UC-04.4 — Thanh toán & Giải ngân Đơn hàng
- **Endpoints:**
  - `GET /orders/me/purchases`, `GET /orders/me/sales`, `GET /orders/{orderId}`
  - `POST /orders/{orderId}/initiate-payment` (`OrderPaymentRequest`: `{ paymentMethod: "WALLET|VNPAY|MOMO", pinCode, returnUrl }`) → `OrderPaymentResponse { status, paymentUrl, order }`
  - `POST /orders/{orderId}/pay` (`EscrowPaymentRequest`: `{ pinCode }`) → `OrderResponse`
  - `POST /orders/{orderId}/shipping` (`ShippingUpdateRequest`: `{ trackingCode, shippingProvider }`) → `OrderResponse`
  - `POST /orders/{orderId}/confirm-delivery` → `OrderResponse`
  - `POST /orders/{orderId}/complete` (`ReviewRequest`: `{ rating: 1..5, comment }`) → `OrderResponse`
- **Cơ chế Giải ngân An toàn (`BR-18`):**
  - Dù Buyer bấm `confirm-delivery` hay `complete` (kèm đánh giá), cả hai nhánh dùng chung hàm `releaseEscrowAndCollectFee(order)`:
    - `platformFee = record.platformFee > 0 ? min(record.platformFee, totalAmount) : roundHalfUp(totalAmount * 0.05)`
    - `netAmount = max(0, totalAmount - platformFee)`
    - Khấu trừ trực tiếp trên `sellerWallet.frozenBalance`: `unfreezeBalance(netAmount)` + `deductFrozenBalance(platformFee)` (giúp không bị kẹt khi ví Seller đã bị khoá `FROZEN` trước đó).
    - Ghi có `platformFee` vào **Ví Admin hệ thống** (`userPort.findAdminUser()`).
    - Nếu là `complete` kèm đánh giá: cộng/trừ uy tín Seller (`BR-04`) và phát `OrderCompletedEvent` gửi thông báo.

#### UC-04.5 — Quản trị Đơn hàng của Admin (`/admin/orders`)
- `GET /admin/orders?status=...&page=1&limit=10` → `PaginatedResult<OrderResponse>`
- `POST /admin/orders/{id}/cancel` (`BR-19`):
  - Nếu `status` là `COMPLETED` hoặc `CANCELLED` → `INVALID_STATUS` (400).
  - Nếu `status` là `PAID`, `SHIPPING` hoặc `DISPUTED` → tự động khoá ví Seller & Buyer (`FOR UPDATE`), chuyển `totalAmount` từ `seller.frozenBalance` về `buyer.availableBalance`, ghi `Transaction(DISPUTE_REFUND, balanceAfter)` rồi chuyển đơn sang `CANCELLED`.

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-16:** Ví ở trạng thái `FROZEN` bị chặn đặt cọc đấu giá, rút tiền và thanh toán đơn bằng ví (`WALLET_FROZEN` 403), nhưng không làm kẹt thao tác hoàn cọc hay giải ngân cho đối tác.
- **FR-17:** Gửi đồng thời 2 request callback VNPay/MoMo cùng mã giao dịch chỉ cộng tiền vào ví hoặc chuyển `Order -> PAID` đúng 1 lần duy nhất.
- **FR-18:** Mọi bản ghi trong `GET /wallets/history` cho các biến động tài chính thành công đều ghi nhận đúng `balance_after`.
- **FR-19:** Cả `confirm-delivery` lẫn `complete` đều khấu trừ đúng `platformFee` (5%) chuyển về Ví Admin hệ thống.
- **FR-20:** Khi Admin huỷ một đơn hàng đã thanh toán (`PAID`/`SHIPPING`/`DISPUTED`), số tiền `totalAmount` được hoàn trả đủ từ `frozen_balance` của Seller về `available_balance` của Buyer.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-04` |
| :--- | :--- | :--- |
| [BR-04](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Biến động Điểm uy tín | Cộng/trừ điểm Seller khi đánh giá `1–5★` |
| [BR-14](./00-tong-quan.md#43-nh%C3%B3m-%C4%91%E1%BA%B7t-gi%C3%A1-anti-snipe-buy-now--%C4%91%C3%B3ng-phi%C3%AAn) | Tịch thu cọc & Huỷ đơn | Phản ứng `DepositForfeitedEvent`, `AuctionRecordAbandonedEvent`, `AuctionFailedEvent` |
| [BR-15](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Chặn chi tiêu ví `FROZEN` | Bảo vệ `freezeBalance`, `deductBalance`, `payWithWallet` |
| [BR-16](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Xác thực PIN & Khấu trừ chênh lệch | `payWithWallet` (`totalAmount - depositAmount`) |
| [BR-17](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Idempotency & Lock Callback | `processCallback` + `ux_transactions_gateway_tx` |
| [BR-18](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Ký quỹ Escrow & Phí 5% | Giữ `frozen` Seller, giải ngân trừ phí về Ví Admin hệ thống |
| [BR-19](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Hoàn tiền khi Admin huỷ đơn | `AdminOrderService.cancelOrder` |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Ledger `balance_after` & Audit Log | Toàn bộ bảng `transactions` & thao tác Admin |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- Mọi thao tác trên `Wallet`, `Transaction`, `Order` phải chạy trong transaction với `PESSIMISTIC_WRITE` (`NFR-03`).
- Số tiền lưu chuẩn `DECIMAL(18, 2)` (`BigDecimal`), hiển thị VND theo Quy chuẩn 6.1; số tài khoản rút tiền che 4 số cuối (`NFR-07`).
- Áp dụng Rate Limit cho endpoint rút tiền `/wallets/withdraw` (`NFR-06`).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu cần lưu |
| :--- | :---: | :--- |
| `WALLET_PIN_CHANGED` | `USER` | `walletId`, thời điểm (không lưu PIN cũ/mới) |
| `WALLET_WITHDRAW_REQUESTED` | `USER` | `walletId`, `amount`, `bank`, STK đã masking |
| `WALLET_STATUS_TOGGLED` | `ADMIN` | `walletId`, `userId`, `status`: `ACTIVE ↔ FROZEN` |
| `ADMIN_ORDER_CANCELLED` / `FORCE_PAID` | `ADMIN` | `orderId`, `status` trước/sau, `refundAmount` |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò |
| :--- | :--- | :--- |
| `/profile/wallet` | Số dư khả dụng/đóng băng, nạp VNPay/MoMo, rút tiền, lịch sử | `USER` |
| `/profile/orders` | Quản lý Đơn mua (chờ trả/đang giao/hoàn thành) & Đơn bán | `USER` |
| `/orders/:orderId/pay` | Trang thanh toán đơn thắng đấu giá (Ví + PIN hoặc Gateway) | `USER` (Buyer) |
| `/payment/:status`, `/wallets/deposit/momo-return` | Trang tiếp nhận & xác minh kết quả từ cổng thanh toán | `USER` |
| `/admin/orders` | Danh sách đơn hàng toàn sàn & `AdminOrderDetailModal` | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Phân quyền Ví & Đơn hàng
- [03-auction-bidding.md](./03-auction-bidding.md) — Nguồn phát sinh đặt cọc & tạo đơn thắng đấu giá
- [05-dispute-resolution.md](./05-dispute-resolution.md) — Hoàn tiền/giải ngân Escrow khi phân xử khiếu nại

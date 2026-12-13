# Nhật ký Rà soát & Ghi vết Quyết định Thiết kế (`_REVIEW-NOTES.md`)

> **Mã tài liệu:** `DOC-REVIEW`  
> **Phạm vi:** Tổng hợp các quyết định kiến trúc & chuẩn hóa mục tiêu (**To-Be**) cho bộ tài liệu đặc tả Auction Platform  
> **Phiên bản:** `v1.0`  
> **Ngày rà soát:** `2026-12-13`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Mục đích Tài liệu

Tài liệu này ghi nhận các **Architectural Decision Records (ADR)** và các điểm chuẩn hóa quan trọng được thống nhất trong bộ đặc tả **To-Be**, nhằm lý giải **tại sao** hệ thống được thiết kế theo hướng này và làm kim chỉ nam khi triển khai tái cấu trúc hoặc nâng cấp mã nguồn thực tế.

---

## 2. Danh mục Quyết định Thiết kế Cốt lõi (ADR Log)

### ADR-01 — Chuẩn hóa Zero Hard-Delete (Soft-Delete toàn hệ thống)
- **Bối cảnh:** Trong nền tảng thương mại điện tử đấu giá có dòng tiền ký quỹ, việc xóa vật lý (`DELETE FROM ...`) các thực thể như `users`, `categories`, `auctions`, `notifications` gây mất dấu vết kiểm toán và rủi ro phá vỡ toàn vẹn tham chiếu khóa ngoại từ `orders`, `transactions`, `disputes`.
- **Quyết định (To-Be):**
  - Mọi thực thể nghiệp vụ bổ sung cột `deleted_at TIMESTAMP NULL` và `deleted_by UUID NULL` (hoặc trạng thái vòng đời `CANCELLED` / `DELETED`).
  - Toàn bộ truy vấn danh sách mặc định lọc `WHERE deleted_at IS NULL` (trừ truy vấn đối soát lịch sử/Audit Log của Admin).
  - Bảng tài chính & kiểm toán (`transactions`, `orders`, `auction_records`, `reputation_histories`, `audit_logs`) áp dụng quy tắc **bất biến (Append-only / Immutable)**.

### ADR-02 — Kiến trúc Sổ cái (Ledger) & Giải ngân Phí Nền tảng Thống nhất
- **Bối cảnh:** Khi xử lý các luồng tiền (nạp, rút, cọc, hoàn cọc, thanh toán Escrow, giải ngân, hoàn tiền khiếu nại), nếu không lưu số dư sau biến động (`balance_after`) và nếu mỗi nhánh giải ngân tự xử lý phí nền tảng khác nhau sẽ gây lệch sổ cái giữa `wallets` và `transactions`.
- **Quyết định (To-Be):**
  - Bổ sung `balance_after DECIMAL(18,2)` vào mọi bản ghi `transactions`.
  - Hợp nhất logic giải ngân Escrow vào một quy trình dùng chung: `platformFee = min(totalAmount, record.platformFee > 0 ? record.platformFee : round(totalAmount * rate))`, trừ trực tiếp `platformFee` từ `frozen_balance` của Seller và giải ngân phần `netAmount` từ `frozen_balance` sang `available_balance` của Seller (cách này đảm bảo việc hoàn tất đơn không bao giờ bị lỗi ngay cả khi ví Seller bị Admin khoá `FROZEN` sau khi bán).
  - Phí nền tảng luôn ghi có vào **Ví Admin hệ thống tập trung** (tra cứu qua tài khoản Admin gốc), không bao giờ cộng vào ví cá nhân của nhân sự Admin thực hiện duyệt.

### ADR-03 — Tách bạch Trạng thái `FROZEN` trên Ví cho Giao dịch Chủ động vs Settlement
- **Bối cảnh:** Khi Admin khoá ví một tài khoản nghi vấn gian lận (`WalletStatus.FROZEN`), người đó không được phép phát sinh cọc đấu giá mới hay rút tiền/thanh toán bằng số dư ví. Tuy nhiên, nếu khóa luôn mọi thao tác `unfreeze`/`deductFrozen`/`addBalance`, các đơn hàng đang dở dang với đối tác khác (hoàn cọc người thua, phân xử tranh chấp hoàn tiền, giải ngân cho Seller) sẽ bị kẹt vĩnh viễn.
- **Quyết định (To-Be):**
  - Chặn `WalletFrozenException` tại `freezeBalance()`, `deductBalance()` và `ensureNotFrozen()` (chủ động từ người dùng).
  - Vẫn cho phép các luồng settlement hệ thống (`unfreezeBalance`, `deductFrozenBalance`, `addBalance`) thực thi dưới sự kiểm soát của transaction lock để bảo vệ quyền lợi đối tác.

### ADR-04 — Chiến lược Lập lịch Hai lớp (`Dual-Layer Scheduler`) & Chống Race Condition
- **Bối cảnh:** Phụ thuộc duy nhất vào Redis Keyspace Expiration có rủi ro mất sự kiện khi Redis restart, bị evict key hoặc mạng gián đoạn; ngoài ra việc gia hạn Anti-Snipe nếu không dời TTL trên Redis sẽ làm phiên đóng non.
- **Quyết định (To-Be):**
  - Khi Anti-Snipe gia hạn `endTime`, giữ nguyên trạng thái phiên là `ACTIVE` (không đổi sang `EXTENDED` gây biến mất khỏi danh sách lọc đang đấu giá) và gọi ngay `scheduleClosure(auctionId, newEndTime)`.
  - Hàm `closeAuction()` khóa `Auction` (`PESSIMISTIC_WRITE`), kiểm tra lại `now >= endTime`; nếu key cũ đến sớm thì dời lịch lại thay vì đóng non.
  - Bổ sung `AuctionLifecycleScheduler` quét CSDL định kỳ mỗi 15 giây cho 3 nhóm việc: kích hoạt `APPROVED`, đóng `ACTIVE`/`EXTENDED`, và xử lý `PENDING_PAYMENT` quá hạn 48h (sử dụng `CAST(status AS String)` để tương thích cả PostgreSQL `NAMED_ENUM` và H2).

### ADR-05 — Idempotency Callback Cổng thanh toán (VNPay / MoMo)
- **Bối cảnh:** Cổng thanh toán có cơ chế gửi IPN lặp lại hoặc người dùng bấm tải lại trang return URL song song với IPN, dễ dẫn đến double-credit nếu chỉ đọc `Transaction` không khóa.
- **Quyết định (To-Be):**
  - `processCallback()` bắt buộc dùng `findByIdForUpdate()` (`PESSIMISTIC_WRITE`), kiểm tra chữ ký, đối chiếu chính xác `amount`, kiểm tra `status == PENDING`, và kiểm tra trùng `(gateway_provider, gateway_tx_id)` cả ở mức ứng dụng lẫn Partial Unique Index dưới CSDL PostgreSQL (`WHERE gateway_tx_id IS NOT NULL`).

### ADR-06 — Mở Quyền Public Đọc Phiên & Danh mục cho `GUEST`
- **Bối cảnh:** Với một nền tảng đấu giá thương mại điện tử công khai, khách vãng lai (`GUEST`) cần được xem trang chủ, danh sách phiên đấu giá (`GET /auctions`), chi tiết phiên (`GET /auctions/{id}`), lịch sử giá ẩn danh (`GET /auctions/{id}/bids`) và danh mục (`GET /auctions/categories`) trước khi bị yêu cầu đăng nhập để đặt giá.
- **Quyết định (To-Be):** Chuẩn hóa trong [rbac.md](./rbac.md) cấu hình cho phép `GUEST` truy cập công khai các API đọc trên (kèm che giấu thông tin nhạy cảm của người đặt giá trên UI/DTO).

### ADR-07 — Bảo mật Phiên Web, Rate Limit & Xác thực Kênh WebSocket Riêng tư
- **Bối cảnh:** Kênh STOMP `/ws/**` mở cho tất cả mà không xác thực khiến người dùng có thể subscribe nhầm hoặc nghe lén thông báo cá nhân của người khác; ngoài ra các API nhạy cảm (`/auth/login`, `/auctions/{id}/bid`, `/wallets/withdraw`) cần chống brute-force/spam.
- **Quyết định (To-Be):**
  - Kênh public phòng đấu giá (`/topic/auction/{id}`) cho phép subscribe công khai để cập nhật giá realtime (`NEW_BID`).
  - Kênh cá nhân (`/topic/notifications/{userId}`, `/user/queue/**`) bắt buộc JWT Interceptor xác thực `CONNECT`/`SUBSCRIBE` khớp đúng `userId`.
  - Mọi sự kiện đẩy ra WebSocket bắt buộc đi qua `@TransactionalEventListener(phase = AFTER_COMMIT)`.
  - Bổ sung Rate Limiting (Sliding Window / Token Bucket trên Redis) cho Auth, Bid, Withdraw, eKYC; cân nhắc lưu Refresh Token qua `HttpOnly` cookie để giảm thiểu rủi ro XSS.

### ADR-08 — Xây dựng Hệ thống Audit Log Tập trung (`MOD-07`)
- **Bối cảnh:** Hệ thống hiện đã có `transactions` (tài chính) và `reputation_histories` (uy tín), nhưng thiếu một sổ nhật ký tập trung ghi lại các hành động hành chính của Admin (sửa/hủy phiên, override eKYC, khoá ví, phân xử tranh chấp, hủy đơn) và thao tác bảo mật người dùng.
- **Quyết định (To-Be):** Thiết kế module `audit` lưu vết bất biến toàn bộ hành động trọng yếu gắn kèm `actor_id`, `actor_role`, `action`, `resource_type`, `resource_id`, `old_value` (JSONB), `new_value` (JSONB), `correlation_id`, `ip_address` và `created_at`.

### ADR-09 — Đồng bộ Tuyến Thanh toán Đơn Thắng Đấu giá Frontend ↔ Backend
- **Bối cảnh:** Trong phiên bản cũ, thông báo `AUCTION_WON` từng trỏ về route di sản `/invoices/:invoice_id/checkout` không khớp với hệ thống `/orders/{orderId}` của Backend; đồng thời thao tác F5 trên `/admin/*` bị redirect nhầm trước khi `/users/my-info` tải xong role.
- **Quyết định (To-Be):** Chuẩn hóa mọi luồng thanh toán đơn thắng đấu giá qua `/orders/:orderId/pay` và `/profile/orders`; đồng thời chuẩn hóa cờ `isHydrating` tại `useAuthStore` để giữ nguyên màn hình chờ xác thực phiên khi tải lại trang quản trị (`NFR-10`).

### ADR-10 — Quản trị Schema Production qua Flyway & Hợp đồng Lỗi RFC 9457
- **Quyết định (To-Be):** Bật Flyway migration làm nguồn duy nhất quản lý thay đổi lược đồ CSDL (`V1` → `V3` → tiếp theo), chuyển `ddl-auto: validate` trên Production; mọi phản hồi lỗi tuân thủ RFC 9457 (`ProblemDetail`) với `code`, `detail` đa ngôn ngữ (`vi`/`en`) và `correlation_id`.

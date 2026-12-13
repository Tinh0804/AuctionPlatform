# Module 05 — Khiếu nại & Phân xử Tranh chấp

> **Mã module:** `MOD-05`  
> **Tên module:** Order Dispute & Arbitration Resolution  
> **Bounded Context:** `dispute` (`com.ecommerce.auctionplatform.modules.dispute`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Cung cấp quy trình giải quyết tranh chấp công bằng và có kiểm soát giữa Buyer và Seller đối với các đơn hàng đang trong quá trình ký quỹ (`PAID` / `SHIPPING`), đóng băng tiền Escrow (`DISPUTED`) cho tới khi `ADMIN` phân xử dứt điểm kèm hệ quả tài chính và điểm uy tín rõ ràng.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Buyer mở khiếu nại cho đơn hàng đủ điều kiện (`PAID` hoặc `SHIPPING`, trong hạn `disputeDaysToExpire = 7` ngày), kèm lý do, mô tả chi tiết và tối đa `5` ảnh bằng chứng (`DisputeEvidence`).
  - Tự động khoá đơn hàng sang trạng thái `DISPUTED` và phát thông báo realtime cho Seller & Admin.
  - Danh sách khiếu nại cá nhân (`/disputes/me`) và chi tiết cho các bên liên quan.
  - Quy trình phân xử của `ADMIN` (`/admin/disputes/{id}/resolve`): ra phán quyết `BUYER_WIN` (hoàn 100% tiền cho Buyer, phạt Seller `-20` điểm uy tín) hoặc `SELLER_WIN` (giải ngân trừ 5% phí nền tảng về Ví Admin hệ thống, phạt Buyer `-10` điểm uy tín).
- **Out-of-Scope:**
  - Trực tiếp thực hiện phép cộng/trừ số dư ví (uỷ thác an toàn cho `MOD-04` qua `DisputeContextPort` / `PaymentDisputeUseCase`).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Gọi đồng bộ | `MOD-04` (`Payment`) | `DisputeContextPort` → `PaymentDisputeUseCase` | Kiểm tra điều kiện đơn hàng, chuyển `Order -> DISPUTED`, thực thi hoàn tiền (`BUYER_WIN`) hoặc giải ngân trừ phí (`SELLER_WIN`). |
| Gọi đồng bộ | `MOD-01` (`Identity`) | `DisputeContextPort` → `UserPort` | Lấy tên các bên, kiểm tra/tìm Admin, cập nhật điểm uy tín (`-20` Seller / `-10` Buyer) & ghi `ReputationHistory`. |
| Gọi đồng bộ | `MOD-06` (`Notification`) | `DisputeNotificationPort` | Gửi thông báo `DISPUTE_OPENED` và `DISPUTE_RESOLVED` cho các bên liên quan. |
| Phát sự kiện | `MOD-07` (`Audit Log`) | `AuditEvent` | Ghi nhận phán quyết tranh chấp, người phân xử và lý do giải quyết. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `dispute:create` | Mở khiếu nại mới cho đơn hàng của mình | ✗ | ✓ (Buyer) | ✓ (Buyer) | ✗ |
| `dispute:read_self` | Xem danh sách & chi tiết khiếu nại liên quan (Buyer/Seller) | ✗ | ✓ (Party) | ✓ (Party) | ✗ |
| `admin_dispute:read_all` | Xem danh sách & chi tiết toàn bộ tranh chấp | ✗ | ✗ | ✗ | ✓ |
| `admin_dispute:resolve` | Phân xử kết quả `BUYER_WIN` / `SELLER_WIN` | ✗ | ✗ | ✗ | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-19** | Buyer | Gửi yêu cầu khiếu nại kèm tối đa 5 ảnh bằng chứng trong vòng 7 ngày khi hàng có vấn đề / chưa giao | Đóng băng tiền Escrow kịp thời để bảo vệ quyền lợi người mua. |
| **US-20** | Buyer / Seller | Theo dõi danh sách và trạng thái giải quyết tranh chấp liên quan đến đơn hàng của mình | Nắm rõ tiến độ xử lý và kết quả phán quyết minh bạch. |
| **US-21** | Admin | Xem đầy đủ bằng chứng, thông tin đơn hàng và phân xử thắng/thua (`BUYER_WIN` hoặc `SELLER_WIN`) | Dứt điểm tranh chấp một cách công bằng, tự động hạch toán tiền và điểm uy tín. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-05.1** | Mở Khiếu nại Đơn hàng | `USER` (Buyer) | Gửi form `/orders/:orderId/dispute` | Kiểm tra Buyer sở hữu đơn, trạng thái `PAID`/`SHIPPING`, chưa quá `7` ngày, chưa có Dispute `OPEN`/`UNDER_REVIEW` → upload tối đa 5 ảnh (`disputes/{disputeId}`) → lưu `Dispute(OPEN)` → `Order -> DISPUTED` → thông báo Seller & Admin. |
| **UC-05.2** | Xem danh sách & Chi tiết Khiếu nại | `USER` (Party), `ADMIN` | Truy cập `/profile/support` hoặc `/admin/disputes` | Tổng hợp thông tin `Dispute` + snapshot `Order` + tên các bên + danh sách `EvidenceResponse` sắp theo `sortOrder`. |
| **UC-05.3** | Phân xử Tranh chấp | `ADMIN` | Gửi quyết định tại `AdminDisputeDetailModal` | Kiểm tra Dispute chưa `RESOLVED`/`CLOSED` → khoá `Order` (`FOR UPDATE`), xác minh `Order == DISPUTED` (`BR-21`) → thực thi `BUYER_WIN` hoặc `SELLER_WIN` → đổi `Dispute -> RESOLVED` + lưu `resolvedById`, `resolution`, `resolvedAt` → phạt uy tín & gửi thông báo kết quả. |

### 3.3. Phân tích Chi tiết Use Case Trọng tâm

#### UC-05.1 — Mở Khiếu nại (`POST /disputes`)
- **Content-Type:** `multipart/form-data`:
  - Phần `request` (`CreateDisputeRequest`):
    ```json
    {
      "orderId": "e4a1f021-...",
      "reason": "Sản phẩm không đúng mô tả",
      "description": "Đồng hồ bị xước mặt kính, thiếu hộp phụ kiện như cam kết."
    }
    ```
  - Phần `files`: `MultipartFile[]` (tối đa `5` ảnh, các ảnh dư bị bỏ qua hoặc từ chối tùy cấu hình; mỗi ảnh `<= 10MB`).
- **Validation & Business Rules (`BR-20`):**
  - `orderId`: `@NotNull`, đơn phải tồn tại (`ORDER_NOT_FOUND` 404).
  - Người gửi phải đúng là `order.buyerId` (`FORBIDDEN` 403).
  - Trạng thái đơn phải là `PAID` hoặc `SHIPPING` (`ORDER_NOT_ELIGIBLE_FOR_DISPUTE` 400).
  - Thời điểm tạo phải `<= order.updatedAt + 7 ngày` (`DISPUTE_EXPIRED` 400).
  - Chưa tồn tại `Dispute` ở trạng thái `OPEN` hoặc `UNDER_REVIEW` cho đơn này (`DISPUTE_ALREADY_EXISTS` 400).
- **Response (`201 Created` / `200 OK` — `DisputeResponse`):** Thông tin khiếu nại kèm `evidences` và `status: "OPEN"`.

#### UC-05.3 — Phân xử Tranh chấp (`POST /admin/disputes/{id}/resolve`)
- **Request DTO (`ResolveDisputeRequest`):**
  ```json
  {
    "outcome": "BUYER_WIN",
    "resolution": "Bằng chứng video/ảnh cho thấy hàng lỗi nghiêm trọng so với mô tả đấu giá."
  }
  ```
- **Ràng buộc an toàn tài chính (`BR-21`):**
  - Kiểm tra `dispute.status != RESOLVED && dispute.status != CLOSED` (`DISPUTE_ALREADY_RESOLVED` 400).
  - `outcome` chỉ nhận `BUYER_WIN` hoặc `SELLER_WIN` (`INVALID_DISPUTE_OUTCOME` 400).
  - Tại `PaymentDisputeService` (`MOD-04`): **khoá `Order` (`findByIdForUpdate`)**, xác minh bắt buộc `order.status == DISPUTED` (`INVALID_STATUS` 400) và khoá `Wallet` các bên (`findByUserIdForUpdate`).
  - Nhánh `BUYER_WIN`: hoàn `100% totalAmount` từ `seller.frozenBalance` về `buyer.availableBalance` (`DISPUTE_REFUND` + `balanceAfter`), `Order -> CANCELLED`, trừ `20` uy tín Seller.
  - Nhánh `SELLER_WIN`: tính `platformFee` (từ phiên hoặc fallback `5%`), trừ `totalAmount` ở `seller.frozenBalance`, giải ngân `totalAmount - platformFee` về `seller.availableBalance` (`ESCROW_RELEASE` + `balanceAfter`), cộng `platformFee` vào **Ví Admin hệ thống** (`PLATFORM_FEE` + `balanceAfter`), `Order -> COMPLETED`, trừ `10` uy tín Buyer.

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-21:** Buyer chỉ mở được khiếu nại khi đơn là `PAID`/`SHIPPING`, trong hạn `7 ngày`, và chưa có khiếu nại đang mở.
- **FR-22:** Mở khiếu nại thành công chuyển `Order -> DISPUTED`, ngăn mọi thao tác giải ngân tự do ở `MOD-04` và gửi thông báo tới Seller & Admin.
- **FR-23:** Không thể phân xử lại một `Dispute` đã `RESOLVED` hoặc `Order` không còn `DISPUTED`.
- **FR-24:** Khi phân xử `SELLER_WIN`, phí nền tảng luôn được chuyển vào Ví Admin hệ thống (không phải ví riêng của nhân sự Admin thực hiện) và lưu kèm `balance_after`.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-05` |
| :--- | :--- | :--- |
| [BR-04](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Biến động Điểm uy tín | Phạt Seller `-20` (`BUYER_WIN`) hoặc Buyer `-10` (`SELLER_WIN`) |
| [BR-18](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Khấu trừ Phí Nền tảng 5% | Tính & chuyển phí về Ví Admin hệ thống khi `SELLER_WIN` |
| [BR-20](./00-tong-quan.md#45-nh%C3%B3m-tranh-ch%E1%BA%A5p-dispute) | Điều kiện mở Khiếu nại | 7 ngày, tối đa 5 ảnh, `PAID`/`SHIPPING`, mỗi đơn 1 Dispute active |
| [BR-21](./00-tong-quan.md#45-nh%C3%B3m-tranh-ch%E1%BA%A5p-dispute) | Phân xử Tranh chấp bất biến | Khoá `Order`/`Wallet`, guard `DISPUTED`, phân bổ tiền & uy tín |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Audit Log | Ghi vết mọi phán quyết của Admin |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- Bằng chứng tranh chấp lưu tách theo folder `disputes/{disputeId}` trên Cloudinary (`NFR-07`).
- Sử dụng `PESSIMISTIC_WRITE` ở lớp thanh toán tranh chấp để đảm bảo phân xử và hoàn tiền không bị chạy đúp nếu có 2 request đồng thời (`NFR-03`).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu `before / after` cần lưu |
| :--- | :---: | :--- |
| `DISPUTE_OPENED` | `USER` (Buyer) | `disputeId`, `orderId`, `reason`, số ảnh bằng chứng |
| `DISPUTE_RESOLVED` | `ADMIN` | `disputeId`, `orderId`, `outcome` (`BUYER_WIN`/`SELLER_WIN`), `resolution`, `resolvedById`, số tiền giải ngân/hoàn |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò |
| :--- | :--- | :--- |
| `/orders/:orderId/dispute` | Biểu mẫu gửi khiếu nại & upload ảnh bằng chứng (`CreateDisputePage`) | `USER` (Buyer) |
| `/profile/support` | Danh sách khiếu nại cá nhân & kết quả xử lý | `USER` |
| `/admin/disputes` | Bảng quản lý khiếu nại & `AdminDisputeDetailModal` phân xử | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Phân quyền mở & giải quyết khiếu nại
- [04-wallet-payment-escrow.md](./04-wallet-payment-escrow.md) — Dòng tiền Escrow bị khoá và giải ngân
- [06-notification-realtime.md](./06-notification-realtime.md) — Thông báo mở/kết thúc tranh chấp

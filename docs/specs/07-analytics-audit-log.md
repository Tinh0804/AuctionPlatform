# Module 07 — Thống kê Doanh thu & Nhật ký Kiểm toán (Analytics & Audit Log)

> **Mã module:** `MOD-07`  
> **Tên module:** Platform Analytics, Revenue Dashboard & Centralized Audit Log  
> **Bounded Context:** `auction` (`AdminStatsService`) + `audit` *(To-Be Dedicated Context)*  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Cung cấp cái nhìn tổng quan chính xác theo thời gian thực cho Quản trị viên về quy mô sàn và doanh thu phí nền tảng (`PLATFORM_FEE`), đồng thời chuẩn hóa **Hệ thống Audit Log Tập trung (bất biến)** nhằm ghi vết toàn bộ thao tác hành chính, thay đổi quyền/trạng thái nhạy cảm và lịch sử biến động dữ liệu quan trọng trên toàn nền tảng.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Dashboard tổng quan của `ADMIN` (`AdminStatsResponse`): tổng số người dùng, tổng số phiên đấu giá, tổng đơn hàng, tổng khiếu nại, tổng doanh thu từ giao dịch `PLATFORM_FEE`, và biểu đồ chuỗi thời gian theo `week` (7 ngày), `month` (30 ngày), `year` (12 tháng).
  - Hệ thống **Audit Log Tập trung (`audit_logs`)** ghi nhận tự động (qua AOP / Domain `AuditEvent` ở pha `AFTER_COMMIT` hoặc `REQUIRES_NEW` cho sự kiện đăng nhập thất bại) mọi thao tác trọng yếu across `MOD-01` → `MOD-06`.
  - Màn hình & API tra cứu Audit Log cho `ADMIN` (lọc theo `actorId`, `action`, `resourceType`, `resourceId`, `correlationId`, khoảng thời gian; phân trang 1-based) và nhật ký bảo mật cá nhân cho `USER`.
- **Out-of-Scope:**
  - Sửa hoặc xóa bản ghi Audit Log (mọi bản ghi Audit Log là **Append-Only / Immutable** theo `BR-23` và `BR-24`).
  - Sổ cái tài chính chi tiết (`transactions`) và lịch sử uy tín (`reputation_histories`) vẫn lưu tại `MOD-04` và `MOD-01`; `MOD-07` liên kết truy vết qua `correlation_id` và `reference_id`.

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Gọi Port | `MOD-01`, `MOD-03`, `MOD-04`, `MOD-05` | `UserStatsPort`, `AuctionRepository`, `PaymentStatsPort`, `DisputeStatsPort` | Tổng hợp số đếm KPI và truy vấn doanh thu `PLATFORM_FEE` nhóm theo ngày/tháng. |
| Lắng nghe sự kiện | Toàn bộ `MOD-01` → `MOD-06` | `AuditEvent` (Internal Event Bus / Aspect + `CorrelationIdFilter`) | Thu thập hành động, `beforeSnapshot`, `afterSnapshot`, `ipAddress`, `userAgent`, `correlationId` đưa vào `audit_logs`. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `admin_stats:read` | Xem dashboard KPI & biểu đồ doanh thu | ✗ | ✗ | ✗ | ✓ |
| `audit_log:read_all` | Tra cứu, lọc & xem chi tiết Audit Log toàn hệ thống | ✗ | ✗ | ✗ | ✓ |
| `audit_log:read_self` | Xem nhật ký bảo mật cá nhân (login, đổi PIN, eKYC) | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-26** | Admin | Xem chỉ số tổng quan (User, Auction, Order, Dispute, Doanh thu) và biểu đồ doanh thu theo tuần/tháng/năm | Theo dõi sức khoẻ tăng trưởng và dòng thu phí nền tảng của hệ thống. |
| **US-27** | Admin | Tìm kiếm, lọc và xem chi tiết thay đổi `before / after` theo `correlationId`, người thao tác hoặc đối tượng | Điều tra nhanh khi phát hiện sự cố nghiệp vụ, khiếu nại nội bộ hoặc sai lệch dữ liệu. |
| **US-28** | Người dùng | Xem nhật ký hoạt động bảo mật cá nhân (lịch sử đăng nhập, đổi PIN, thay đổi SĐT) | Sớm phát hiện truy cập bất thường vào tài khoản của mình. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-07.1** | Xem Dashboard Thống kê & Doanh thu | `ADMIN` | Mở `/admin` với `period = week \| month \| year` | Tổng hợp tổng số từ 4 module → truy vấn tổng `PLATFORM_FEE` → nhóm doanh thu theo ngày (`YYYY-MM-DD`) hoặc tháng (`YYYY-MM`) → trả `AdminStatsResponse`. |
| **UC-07.2** | Ghi nhận Audit Log tự động (System Pipeline) | System | Khi phát sinh `AuditEvent` tại `MOD-01`..`MOD-06` | Lấy ngữ cảnh từ `SecurityContext` + `CorrelationIdFilter` + HTTP IP → lọc/che trường nhạy cảm (password, PIN, JWT, full CCCD) → lưu bất biến vào `audit_logs`. |
| **UC-07.3** | Tra cứu Audit Log Toàn hệ thống | `ADMIN` | Mở `/admin/audit-logs` & lọc tiêu chí | Truy vấn phân trang 1-based theo `action`, `resourceType`, `actorId`, `correlationId`, `from..to` → hiển thị diff `oldValue` vs `newValue`. |
| **UC-07.4** | Xem Nhật ký Bảo mật Cá nhân | `USER` | Mở `/profile/settings` | Truy vấn chỉ các bản ghi `audit_logs` thuộc phạm vi bảo mật của `currentUserId`. |

### 3.3. Phân tích Chi tiết Use Case & Thiết kế Dữ liệu

#### UC-07.1 — Dashboard Thống kê (`GET /admin/stats/overview?period=week|month|year`)
- **Response DTO (`AdminStatsResponse`):**
  ```json
  {
    "totalUsers": 1240,
    "totalAuctions": 385,
    "totalOrders": 290,
    "totalDisputes": 14,
    "totalRevenue": 48500000.00,
    "chartData": [
      { "date": "2026-12-07", "revenue": 2500000.00 },
      { "date": "2026-12-08", "revenue": 4100000.00 }
    ]
  }
  ```
- **Quy tắc tính toán:**
  - `totalRevenue` chỉ tính tổng `amount` các `Transaction` có `type = 'PLATFORM_FEE'` và `status = 'SUCCESS'` (đảm bảo khớp với số dư Ví Admin hệ thống).
  - `period = "year"`: 12 tháng gần nhất nhóm theo `YYYY-MM`; `period = "month"`: 30 ngày gần nhất nhóm theo `YYYY-MM-DD`; mặc định `"week"`: 7 ngày gần nhất.

#### UC-07.2 & UC-07.3 — Cấu trúc Bảng & API Audit Log Tập trung (To-Be)
- **Schema chuẩn (`audit_logs` — Append-Only):**
  | Cột | Kiểu dữ liệu | Mô tả |
  | :--- | :--- | :--- |
  | `id` | `UUID` (PK) | Định danh duy nhất bản ghi |
  | `actor_id` | `UUID` (Nullable) | ID hồ sơ người thực hiện (`NULL` nếu hệ thống Scheduler / Guest login fail) |
  | `actor_role` | `VARCHAR(30)` | `ADMIN`, `USER`, `SYSTEM`, `GUEST` |
  | `action` | `VARCHAR(80)` | Mã hành động chuẩn hóa (`USER_STATUS_TOGGLED`, `AUCTION_REVIEWED`, `DISPUTE_RESOLVED`...) |
  | `resource_type` | `VARCHAR(50)` | `USER`, `WALLET`, `CATEGORY`, `AUCTION`, `ORDER`, `DISPUTE`, `NOTIFICATION` |
  | `resource_id` | `UUID` (Nullable) | ID đối tượng bị tác động |
  | `old_value` | `JSONB` | Ảnh chụp giá trị trước thay đổi (đã loại bỏ secret/PIN/password) |
  | `new_value` | `JSONB` | Ảnh chụp giá trị sau thay đổi |
  | `correlation_id` | `VARCHAR(64)` | Đồng bộ `X-Correlation-Id` để khớp với application logs |
  | `ip_address` | `VARCHAR(45)` | Địa chỉ IP nguồn đã chuẩn hoá qua forward headers |
  | `created_at` | `TIMESTAMP NOT NULL` | Thời điểm phát sinh sự kiện (múi giờ hệ thống, không cho phép update) |

- **Endpoints Tra cứu Audit Log (To-Be):**
  - `GET /admin/audit-logs?actorId=&action=&resourceType=&resourceId=&correlationId=&from=&to=&page=1&limit=20` → `PaginatedResult<AuditLogResponse>`
  - `GET /admin/audit-logs/{id}` → `AuditLogDetailResponse` (hiển thị JSON diff `oldValue` vs `newValue`)
  - `GET /users/my-info/security-logs?page=1&limit=10` → `PaginatedResult<SecurityLogResponse>` (giới hạn sự kiện bảo mật cá nhân: `USER_LOGIN`, `USER_LOGIN_FAILED`, `WALLET_PIN_CHANGED`, `USER_EKYC_VERIFIED`).

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-29:** `GET /admin/stats/overview` trả về đúng tổng `PLATFORM_FEE` thành công và chuỗi dữ liệu khớp với chu kỳ `week`/`month`/`year`.
- **FR-30:** Mọi hành động thay đổi trạng thái quan trọng của Admin (khoá user, khoá ví, duyệt/huỷ phiên, huỷ đơn hoàn tiền, phân xử khiếu nại, gửi broadcast) đều sinh đúng 1 bản ghi trong `audit_logs` chứa `correlation_id`, `old_value`, `new_value`.
- **FR-31:** Không có bất kỳ API nào cho phép `PUT`, `PATCH` hoặc `DELETE` trên bảng `audit_logs`; trường mật khẩu, mã PIN và token tuyệt đối không xuất hiện trong `old_value` hoặc `new_value`.
- **FR-32:** Admin có thể tìm nhanh toàn bộ chuỗi tác động của một sự cố bằng cách lọc theo `correlation_id` hoặc `resource_id`.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-07` |
| :--- | :--- | :--- |
| [BR-18](./00-tong-quan.md#44-nh%C3%B3m-v%C3%AD-%C4%91i%E1%BB%87n-t%E1%BB%AD-thanh-to%C3%A1n-escrow--ph%C3%AD-n%E1%BB%81n-t%E1%BA%A3ng) | Khấu trừ Phí Nền tảng thống nhất | Nguồn dữ liệu doanh thu `PLATFORM_FEE` cho Dashboard |
| [BR-23](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Không Xóa Cứng (Immutable Ledger) | Cấm sửa/xóa bản ghi trong `audit_logs` |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Bắt buộc ghi Audit Log | Chuẩn hóa nội dung, `correlation_id` và phạm vi sự kiện |

---

## 5. Ràng buộc Phi chức năng & Bảo mật Kiểm toán

- Đánh chỉ mục B-Tree/GIN trên `audit_logs(created_at DESC)`, `(resource_type, resource_id)`, `(actor_id)` và `(correlation_id)` để truy vấn tra cứu phản hồi `< 300ms` (`NFR-01`).
- Không ghi dữ liệu nhạy cảm (`passWord`, `pinCode`, `new_pin`, `token`, `refreshToken`, ảnh thô CCCD) vào cột JSONB của `audit_logs` (`NFR-05`, `NFR-07`).
- Đồng bộ `X-Correlation-Id` từ `CorrelationIdFilter` vào MDC log, JSON lỗi RFC 9457 và bảng `audit_logs` (`NFR-09`).
- Khuyến nghị cấu hình định kỳ archive dữ liệu `audit_logs` cũ hơn 12 tháng sang cold storage mà vẫn bảo toàn tính bất biến.

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò |
| :--- | :--- | :--- |
| `/admin` | Dashboard Tổng quan KPI & Biểu đồ doanh thu (`AdminDashboardPage`) | `ADMIN` |
| `/admin/audit-logs` | Trang tra cứu Nhật ký Kiểm toán & JSON Diff Viewer *(To-Be)* | `ADMIN` |
| `/profile/settings` | Thiết lập bảo mật & xem nhật ký đăng nhập/đổi PIN cá nhân | `USER` |

### 6.2. Tài liệu Liên quan
- [README.md](./README.md) — Nguyên tắc Zero Hard-Delete & Auditability
- [00-tong-quan.md](./00-tong-quan.md) — Kiến trúc tổng thể & `NFR-09`
- [rbac.md](./rbac.md) — Phân quyền xem thống kê & Audit Log
- [_REVIEW-NOTES.md](./_REVIEW-NOTES.md) — Chi tiết `ADR-08` về kiến trúc Audit Log

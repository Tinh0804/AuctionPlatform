# Module 01 — Xác thực, Định danh, Hồ sơ & Quản trị Người dùng

> **Mã module:** `MOD-01`  
> **Tên module:** Auth, Identity, Profile, eKYC & User Administration  
> **Bounded Context:** `identity` (`com.ecommerce.auctionplatform.modules.identity`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md) · [_REVIEW-NOTES.md](./_REVIEW-NOTES.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Quản lý toàn bộ vòng đời định danh của người dùng trên nền tảng đấu giá: đăng ký, đăng nhập (Local + Google/Facebook OAuth2), quản lý vòng đời JWT/Refresh Token/Blacklist, hồ sơ cá nhân, sổ địa chỉ giao hàng, xác thực danh tính điện tử (eKYC CCCD), lịch sử điểm uy tín và công cụ quản trị người dùng của `ADMIN`.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Đăng ký tài khoản mới (`USER`), tự động khởi tạo ví tiền mặc định (`MOD-04` qua `UserRegisteredEvent`).
  - Đăng nhập tên tài khoản/mật khẩu (`LOCAL`), đăng nhập OAuth2 (Google, Facebook), làm mới token (`refresh`) và đăng xuất thu hồi token (`logout` + Redis Blacklist).
  - Quản lý hồ sơ cá nhân (`/users/my-info`), tải ảnh đại diện (Cloudinary), xác thực đổi SĐT qua Firebase ID token, CRUD sổ địa chỉ (`Address`, soft-delete).
  - Xác thực eKYC 2 mặt CCCD qua FPT.AI OCR & lưu ảnh bảo mật `private` trên Cloudinary.
  - Theo dõi điểm uy tín (`reputationScore`) và sổ `ReputationHistory`.
  - Quản trị người dùng của `ADMIN`: tìm kiếm/phân trang 1-based, chỉnh sửa thông tin, khoá/mở khoá tài khoản, override trạng thái eKYC và soft-delete người dùng.
- **Out-of-Scope:**
  - Xử lý số dư tiền tệ & PIN ví (thuộc `MOD-04`).
  - Quyết định trừ điểm uy tín từ bỏ cọc hoặc khiếu nại (phát sinh từ `MOD-03`/`MOD-04`/`MOD-05`, `MOD-01` cung cấp cổng ghi nhận `ReputationHistory`).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế (To-Be) | Mục đích |
| :--- | :--- | :--- | :--- |
| Phát sự kiện | `MOD-04` (Wallet) | `UserRegisteredEvent` (`AFTER_COMMIT`) | Tự động tạo ví `ACTIVE` số dư `0 ₫` ngay khi User đăng ký thành công. |
| Phát sự kiện | `MOD-06` (Notification) | `UserVerifiedEvent` (`AFTER_COMMIT`) | Gửi thông báo chúc mừng hoàn tất eKYC và mở quyền Seller. |
| Cung cấp Port | `MOD-03`, `MOD-04`, `MOD-05`, `MOD-07` | Port/Out (`AuctionUserPort`, `UserPort`, `UserStatsPort`) | Cung cấp hồ sơ, kiểm tra điều kiện Seller (`BR-05`), đổi điểm uy tín (`BR-04`), lấy Ví Admin hệ thống. |
| Phát sự kiện | `MOD-07` (Audit Log) | `AuditEvent` | Ghi vết đăng nhập thất bại, đổi trạng thái active, override eKYC, soft-delete user. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `auth:register` | Đăng ký tài khoản mới | ✓ | ✗ | ✗ | ✗ |
| `auth:login` | Đăng nhập Local / OAuth2 / Refresh token | ✓ | ✓ | ✓ | ✓ |
| `auth:logout` | Đăng xuất & vô hiệu hóa JWT hiện tại | ✗ | ✓ | ✓ | ✓ |
| `profile:read_self` | Xem thông tin cá nhân & thông tin ví tóm tắt | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `profile:update_self` | Sửa thông tin, avatar, SĐT | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `address:manage_self` | Quản lý sổ địa chỉ giao hàng cá nhân | ✗ | ✓ (Owner) | ✓ (Owner) | ✓ (Owner) |
| `ekyc:submit` | Gửi ảnh CCCD xác thực danh tính | ✗ | ✓ (Owner) | ✓ (Owner) | ✗ |
| `admin_user:read_all` | Tìm kiếm & xem chi tiết người dùng | ✗ | ✗ | ✗ | ✓ |
| `admin_user:update` | Chỉnh sửa thông tin hồ sơ & uy tín | ✗ | ✗ | ✗ | ✓ |
| `admin_user:toggle_active` | Khoá / Mở khoá hoạt động tài khoản | ✗ | ✗ | ✗ | ✓ |
| `admin_user:verify_override` | Duyệt / Từ chối thủ công eKYC | ✗ | ✗ | ✗ | ✓ |
| `admin_user:soft_delete` | Soft-delete tài khoản người dùng | ✗ | ✗ | ✗ | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-01** | Khách vãng lai | Đăng ký tài khoản bằng tên đăng nhập, mật khẩu, họ tên, SĐT, email | Có tài khoản định danh duy nhất và ví sẵn sàng tham gia đấu giá. |
| **US-02** | Người dùng | Đăng nhập bằng tài khoản thường hoặc Google/Facebook OAuth2 | Truy cập nhanh vào hệ thống và duy trì phiên qua Access/Refresh Token. |
| **US-03** | Người dùng | Cập nhật hồ sơ cá nhân, ảnh đại diện, SĐT (Firebase OTP) và sổ địa chỉ | Quản lý thông tin liên hệ và địa chỉ nhận hàng chính xác khi thắng đấu giá. |
| **US-04** | Người dùng | Tải ảnh 2 mặt CCCD để xác thực eKYC | Nâng cấp trạng thái lên `VERIFIED` nhằm đủ điều kiện tạo phiên đấu giá (`Seller`). |
| **US-05** | Admin | Tìm kiếm, lọc, xem chi tiết, khoá/mở khoá, duyệt eKYC hoặc soft-delete người dùng | Vận hành cộng đồng minh bạch và xử lý tài khoản vi phạm mà không mất dữ liệu lịch sử. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-01.1** | Đăng ký tài khoản | `GUEST` | Gửi form đăng ký | Kiểm tra trùng `username`/`email`/`phone` → băm BCrypt → tạo `Account(USER)` + `User(reputation=100, UNVERIFIED)` → phát `UserRegisteredEvent`. |
| **UC-01.2** | Đăng nhập / OAuth2 / Refresh | `GUEST`, `USER`, `ADMIN` | Gửi thông tin đăng nhập hoặc `code` OAuth2 | Kiểm tra mật khẩu / đổi mã OAuth2 → kiểm tra `isActive` & chưa soft-delete → cấp `token` (3600s) + `refreshToken` (36000s). |
| **UC-01.3** | Đăng xuất | `USER`, `ADMIN` | Bấm Đăng xuất | Đưa `jti` của token vào Redis Blacklist với TTL còn lại → ghi Audit Log. |
| **UC-01.4** | Quản lý hồ sơ & Sổ địa chỉ | `USER`, `ADMIN` | Truy cập `/profile/personal` | Cập nhật `User`, upload avatar Cloudinary, verify Firebase token đổi SĐT, CRUD & soft-delete `Address` (`BR-23`). |
| **UC-01.5** | Xác thực eKYC CCCD | `USER` | Tải 2 ảnh CCCD tại `/ekyc` | Kiểm tra Rate Limit → gọi FPT.AI OCR đọc CCCD/ngày sinh/giới tính → upload ảnh `private` Cloudinary → lưu `User(VERIFIED)` → phát `UserVerifiedEvent`. |
| **UC-01.6** | Quản trị người dùng | `ADMIN` | Thao tác tại `/admin/users` | Tìm kiếm non-admin 1-based → sửa hồ sơ / toggle active (+ blacklist token đang sống) / override `verificationStatus` / soft-delete (`BR-23`). |

### 3.3. Phân tích Chi tiết các Use Case Trọng tâm

#### UC-01.1 — Đăng ký tài khoản (`POST /auth/register`)
- **Request DTO (`RegisterRequest`):**
  ```json
  {
    "userName": "nguyen_van_a",
    "passWord": "StrongPassword@123",
    "fullName": "Nguyễn Văn A",
    "phone": "0901234567",
    "email": "vana@example.com"
  }
  ```
- **Response DTO (`201 Created` — `UserResponse`):** Trả về hồ sơ vừa tạo (không bao gồm mật khẩu), `verificationStatus: "UNVERIFIED"`, `reputationScore: 100`.
- **Validation & Business Rules:**
  - `userName`: `@NotBlank`, độ dài `>= 3`; duy nhất (`USERNAME_EXISTED` 400).
  - `passWord`: `@NotBlank`, độ dài `>= 5` (khuyến nghị To-Be `>= 8` kèm chữ + số).
  - `phone`, `email`: `@NotBlank`, đúng định dạng `@Email`; duy nhất (`EMAIL_EXISTED`, `PHONE_EXISTED` 400).
  - Tham chiếu `BR-01`, `BR-04`.
- **UI/UX:** Form đăng ký với validate inline, báo lỗi chi tiết từ trường `detail` của ProblemDetails.

#### UC-01.2 — Đăng nhập, OAuth2 & Làm mới phiên
- **Endpoints:**
  - `POST /auth/login` (`LoginRequest`: `{ userName, passWord }`) → `AuthenticationResponse { token, refreshToken, authenticated }`
  - `POST /auth/oauth2/external-login` (`ExchangeTokenRequest` snake_case: `{ code, provider, redirect_uri }`)
  - `POST /auth/refresh` (`RefreshRequest`: `{ token, refreshToken }`)
- **Xử lý lỗi (RFC 9457):** `USER_OR_PASSWORD_INCORRECT` (401), `ACCOUNT_INACTIVE` (403), `TOKEN_BLACKLISTED` (401), `TOKEN_EXPIRED` (401), `EXCHANGE_TOKEN_FAIL` (400).
- **UI/UX (NFR-10):** Lưu token, tải `/users/my-info` ngay khi khởi động app (`App.jsx`); khi F5 tại `/admin/*`, giữ trạng thái `isHydrating` trước khi `AdminProtectedRoute` kiểm tra quyền.

#### UC-01.5 — Xác thực eKYC CCCD (`POST /ekyc/verify`)
- **Content-Type:** `multipart/form-data` (`frontImage`, `backImage`).
- **Response (`200 OK`):** Xác nhận cập nhật trạng thái xác thực thành công.
- **Validation & Business Rules (`BR-03`):**
  - Bắt buộc đủ 2 file ảnh mặt trước và mặt sau, dung lượng mỗi file `<= 10MB`, định dạng ảnh hợp lệ (`INVALID_EKYC_IMAGE` 400).
  - FPT.AI OCR phải trích xuất được `idCard` và `dateOfBirth`; nếu không đọc được → `EKYC_ID_NOT_FOUND` (400).
  - Không cho phép dùng một số CCCD đã `VERIFIED` trên tài khoản khác đang hoạt động.
  - Ảnh tải lên Cloudinary với tùy chọn `type: "private"` (`NFR-07`).

#### UC-01.6 — Quản trị Người dùng (`ADMIN` — `/admin/users`)
- **Endpoints:**
  - `GET /admin/users?keyword=...&page=1&limit=10&sortBy=createdAt&ascending=false` → `PaginatedResult<UserResponse>` (trang `meta.page` bắt đầu từ `1`).
  - `GET /admin/users/{id}` → `UserResponse` kèm ví tóm tắt (`WalletResponse`) và lịch sử uy tín.
  - `PUT /admin/users/{id}/toggle-active` → Đảo trạng thái `isActive`; nếu chuyển sang `false` lập tức vô hiệu hóa phiên hiện hành.
  - `PUT /admin/users/{id}/verification` → Override trạng thái `VERIFIED` / `REJECTED` / `UNVERIFIED`.
  - `PUT /admin/users/{id}` (`AdminUserUpdateRequest`: `name`, `phone`, `email`, `identityCard`, `gender`, `dob`, `reputationScore >= 0`).
  - `DELETE /admin/users/{id}` → Thực hiện **Soft-Delete** (`deleted_at = NOW()`, `isActive = false`, thu hồi token), trả về `204 No Content` (`BR-23`).

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-01:** Đăng ký trùng `username`/`email`/`phone` đều bị từ chối với mã lỗi tương ứng và HTTP `400`; đăng ký thành công tự động tạo ví với số dư `0 ₫`.
- **FR-02:** Tài khoản bị khoá (`isActive = false`) hoặc soft-delete không thể đăng nhập hay refresh token; token đã đăng xuất bị từ chối ngay lập tức qua Redis Blacklist.
- **FR-03:** Xác thực eKYC thành công lưu ảnh ở chế độ `private` và cập nhật `verificationStatus = VERIFIED` kèm ngày sinh, giới tính, CCCD.
- **FR-04:** Danh sách `/admin/users` với `?page=1` trả về `meta.page == 1` đúng chuẩn 1-based pagination.
- **FR-05:** Lệnh `DELETE /admin/users/{id}` không xóa vật lý bản ghi khỏi CSDL mà gán `deleted_at` và ghi Audit Log.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-01` |
| :--- | :--- | :--- |
| [BR-01](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Duy nhất định danh tài khoản & băm BCrypt | Đăng ký & cập nhật SĐT/Email |
| [BR-02](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Trạng thái hoạt động tài khoản | Đăng nhập, Refresh Token, Admin toggle active |
| [BR-03](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Điều kiện xác thực eKYC | `POST /ekyc/verify` |
| [BR-04](./00-tong-quan.md#41-nh%C3%B3m-identity-ekyc--uy-t%C3%ADn) | Quy tắc biến động Điểm uy tín | Khởi tạo `100`, ghi vết `ReputationHistory` |
| [BR-05](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Điều kiện mở phiên của Seller (`18+`, `VERIFIED`, `>= 50`) | Cung cấp dữ liệu xác minh qua `AuctionUserPort` |
| [BR-23](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Không Xóa Cứng (Soft-Delete) | `DELETE /admin/users/{id}` và `DELETE /addresses/{id}` |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Bắt buộc ghi Audit Log | Thay đổi tài khoản, eKYC, quyền truy cập |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- Áp dụng **Rate Limiting (`NFR-06`)**: tối đa 10 lần/phút/IP cho `/auth/login`, 5 lần/giờ/User cho `/ekyc/verify`.
- Mật khẩu không xuất hiện trong JSON response, log ứng dụng hay DTO (`NFR-05`).
- CCCD trên danh sách Admin và ảnh CCCD tuân thủ quy tắc masking & private URL (`NFR-07`).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu `before / after` cần lưu |
| :--- | :---: | :--- |
| `USER_LOGIN_FAILED` | `GUEST` | `username`, lý do thất bại, IP |
| `USER_STATUS_TOGGLED` | `ADMIN` | `isActive`: trước → sau, `targetUserId` |
| `USER_EKYC_VERIFIED` / `OVERRIDE` | `USER` / `ADMIN` | `verificationStatus`: trước → sau (không lưu ảnh thô) |
| `USER_REPUTATION_CHANGED` | `ADMIN` / System | `score` trước → sau, lý do, `referenceId` |
| `USER_SOFT_DELETED` | `ADMIN` | `deleted_at`, `deleted_by` |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò được truy cập |
| :--- | :--- | :--- |
| `/login`, `/register`, `/oauth2/callback/:provider` | Đăng nhập / Đăng ký / Callback OAuth2 | `GUEST` |
| `/admin/login` | Cổng đăng nhập riêng cho Quản trị viên | `GUEST` |
| `/profile/personal` | Hồ sơ cá nhân, SĐT, Avatar, Sổ địa chỉ & Uy tín | `USER`, `ADMIN` |
| `/ekyc` | Tải ảnh CCCD xác thực danh tính | `USER` |
| `/admin/users` | Quản trị danh sách người dùng & chi tiết | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Ma trận phân quyền chi tiết `MOD-01`
- [03-auction-bidding.md](./03-auction-bidding.md) — Cách `MOD-03` tiêu thụ điều kiện Seller `BR-05`
- [04-wallet-payment-escrow.md](./04-wallet-payment-escrow.md) — Khởi tạo ví khi đăng ký thành công
- [07-analytics-audit-log.md](./07-analytics-audit-log.md) — Nhật ký Audit Log bảo mật

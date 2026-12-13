# Module 02 — Danh mục & Quản lý Sản phẩm Đấu giá

> **Mã module:** `MOD-02`  
> **Tên module:** Catalog, Category & Product Management  
> **Bounded Context:** `product` (`com.ecommerce.auctionplatform.modules.product`)  
> **Phiên bản:** `v1.0 (To-Be Target Specification)`  
> **Trạng thái:** `Ready for Review`  
> **Tài liệu liên quan:** [README.md](./README.md) · [00-tong-quan.md](./00-tong-quan.md) · [rbac.md](./rbac.md)

---

## 1. Tổng quan & Phạm vi Nghiệp vụ

### 1.1. Mục tiêu
Quản lý cây danh mục sản phẩm đấu giá (`Category`) và hồ sơ tài sản mang lên sàn (`Product` + thư viện hình ảnh `Image`), đảm bảo thông tin mô tả tài sản, xuất xứ, tình trạng và bộ ảnh bìa/chi tiết được kiểm soát đồng bộ với vòng đời phiên đấu giá.

### 1.2. Phạm vi Chức năng (Scope)
- **In-Scope:**
  - Tra cứu danh mục công khai đang hoạt động (`GUEST`, `USER`, `ADMIN`).
  - Quản trị danh mục (`Category`): tạo mới, chỉnh sửa, tải ảnh danh mục lên Cloudinary, phân cấp danh mục cha (`parentId`) và soft-delete (`deleted_at`).
  - Quản lý `Product` và `Image` (chọn 1 ảnh bìa `cover = true`, thứ tự `sortOrder`): khởi tạo khi Seller mở phiên, cập nhật trước khi phiên bắt đầu, đánh dấu trạng thái kiểm duyệt `APPROVED` / `REJECTED` theo kết quả duyệt phiên.
- **Out-of-Scope:**
  - Thiết lập giá, thời gian đấu giá, đặt giá (thuộc `MOD-03`).

### 1.3. Ranh giới & Giao tiếp Liên Module

| Hướng | Giao tiếp với | Cơ chế | Mục đích |
| :--- | :--- | :--- | :--- |
| Được gọi từ | `MOD-03` (`Auction`) | Port/Out (`AuctionCatalogPort`) | Tạo `Product` mới, lưu `Image`, cập nhật thông tin sản phẩm (`BR-08`), đánh dấu duyệt sản phẩm, batch fetch product/images cho danh sách phiên (`NFR-02`). |
| Được gọi từ | `MOD-04` (`Payment`), `MOD-05` (`Dispute`) | Port/Out qua `AuctionRecordView` | Hiển thị tên sản phẩm và ảnh đại diện trên Đơn hàng và Hồ sơ khiếu nại. |
| Phát sự kiện | `MOD-07` (`Audit Log`) | `AuditEvent` | Ghi nhận thao tác CRUD/soft-delete danh mục và kiểm duyệt sản phẩm của `ADMIN`. |

---

## 2. Ma trận Phân quyền RBAC của Module

Trích xuất từ [rbac.md](./rbac.md):

| Permission Key | Mô tả | `GUEST` | `USER` | `USER_SELLER` | `ADMIN` |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `category:read_public` | Xem danh sách danh mục đang hoạt động | ✓ | ✓ | ✓ | ✓ |
| `category:create` | Tạo danh mục mới kèm ảnh | ✗ | ✗ | ✗ | ✓ |
| `category:update` | Chỉnh sửa tên, mô tả, ảnh danh mục | ✗ | ✗ | ✗ | ✓ |
| `category:soft_delete` | Soft-delete danh mục (`BR-23`) | ✗ | ✗ | ✗ | ✓ |
| `product:create` | Tạo tài sản đấu giá mới (gắn liền mở phiên) | ✗ | ✗ | ✓ (Verified) | ✓ |
| `product:update` | Cập nhật mô tả, nguồn gốc, tình trạng, năm SX trước giờ mở phiên | ✗ | ✗ | ✓ (Owner) | ✓ |

---

## 3. Nội dung Đặc tả Chi tiết

### 3.1. Bảng User Stories (`US-xx`)

| Mã US | Persona | Hành động | Mục đích |
| :--- | :--- | :--- | :--- |
| **US-06** | Khách / Bidder | Xem danh sách danh mục sản phẩm có ảnh minh họa rõ ràng | Lọc nhanh các phiên đấu giá theo nhóm tài sản quan tâm. |
| **US-07** | Verified Seller | Nhập thông tin sản phẩm (tên, xuất xứ, tình trạng, mô tả, năm sản xuất) và tải nhiều ảnh kèm phiên | Trình bày tài sản minh bạch để thu hút người đấu giá. |
| **US-08** | Admin | Tạo, sửa, thay ảnh và soft-delete danh mục sản phẩm | Duy trì cấu trúc phân loại gọn gàng mà không làm hỏng dữ liệu sản phẩm cũ. |

### 3.2. Bảng Use Cases (`UC-xx`)

| Mã UC | Tên Use Case | Actor | Trigger | Luồng xử lý chính |
| :--- | :--- | :--- | :--- | :--- |
| **UC-02.1** | Xem danh sách danh mục | `GUEST`, `USER`, `ADMIN` | Mở trang chủ / trang lọc / tạo phiên | Trả về các `Category` chưa soft-delete (`deleted_at IS NULL`) kèm `imageUrl`, `parentId`. |
| **UC-02.2** | Quản trị danh mục (CRUD & Soft-Delete) | `ADMIN` | Thao tác tại `/admin/categories` | Validate `name`, kiểm tra `parentId` (nếu có), upload `image` lên Cloudinary → lưu / cập nhật / gán `deleted_at`. |
| **UC-02.3** | Tạo & quản lý tài sản đấu giá | `USER_SELLER`, `ADMIN` | Gọi qua luồng tạo/sửa phiên `MOD-03` | Tạo `Product` gắn `sellerId` + `categoryId`, lưu danh sách `Image` (ảnh đầu `isCover = true`), đồng bộ trạng thái duyệt từ phiên. |

### 3.3. Phân tích Chi tiết Use Case Trọng tâm

#### UC-02.2 — Quản trị Danh mục (`ADMIN`)
- **Endpoints:**
  - `GET /auctions/categories` (Public) → `List<CategoryResponse>`
  - `POST /admin/categories` (`multipart/form-data` — `CategoryRequest`) → `201 Created` `CategoryResponse`
  - `PUT /admin/categories/{id}` (`multipart/form-data` — `CategoryRequest`) → `200 OK` `CategoryResponse`
  - `DELETE /admin/categories/{id}` → `204 No Content` (Soft-Delete)
- **DTO (`CategoryRequest` & `CategoryResponse`):**
  ```json
  // Request (multipart/form-data)
  {
    "name": "Đồng hồ cao cấp",
    "description": "Đồng hồ cơ Thụy Sĩ và sưu tầm",
    "parentId": null,
    "image": "<MultipartFile>"
  }

  // Response (CategoryResponse)
  {
    "id": "b3b7c8e0-1d4a-4e2b-9f1a-9f8e7d6c5b4a",
    "name": "Đồng hồ cao cấp",
    "description": "Đồng hồ cơ Thụy Sĩ và sưu tầm",
    "parentId": null,
    "imageUrl": "https://res.cloudinary.com/.../categories/clock.webp"
  }
  ```
- **Validation & Business Rules:**
  - `name`: `@NotBlank`, tối đa 150 ký tự; không trùng tên với danh mục đang hoạt động cùng cấp.
  - Nếu có `parentId`: danh mục cha phải tồn tại và không tạo vòng lặp tự trỏ (`parentId != id`).
  - Không cho phép soft-delete danh mục đang có phiên đấu giá `ACTIVE` / `PENDING` / `APPROVED` tham chiếu trực tiếp (hoặc chuyển trạng thái ngừng nhận phiên mới, vẫn hiển thị trên lịch sử sản phẩm cũ — `BR-23`).
- **Xử lý lỗi:** `CATEGORY_NOT_FOUND` (404), `BAD_REQUEST` (400).
- **UI/UX:** Trang `/admin/categories` hiển thị dạng bảng + modal `AdminCategoryModal` cho xem trước ảnh upload.

#### UC-02.3 — Khởi tạo & Cập nhật Tài sản (`Product` & `Image`)
- **Thuộc tính cốt lõi của `Product`:**
  - `id` (UUID), `userId` (UUID người tạo), `categoryId` (UUID), `name` (`<= 255`), `condition` (`NEW`, `LIKE_NEW`, `USED`, `ANTIQUE`...), `origin` (Xuất xứ), `manufactureYear` (Năm sản xuất), `description` (`<= 2000`), `status` (`PENDING`, `APPROVED`, `REJECTED`).
- **Quy tắc hình ảnh:**
  - Ảnh upload lên folder `products/{productId}` trên Cloudinary.
  - Ảnh có `sortOrder == 0` mặc định gán `cover = true` làm ảnh bìa trên danh sách đấu giá (`AuctionResponse.coverImage`).
- **Batch Optimization (`NFR-02`):** Truy vấn danh sách sản phẩm và ảnh cho trang `/auctions` thực hiện theo lô (`IN (:productIds)`) nhằm tránh lỗi N+1 queries.

### 3.4. Tiêu chí Nghiệm thu Chức năng (`FR-xx`)

- **FR-06:** `GUEST` có thể gọi `GET /auctions/categories` và nhận danh sách danh mục đang hoạt động kèm `imageUrl` hợp lệ.
- **FR-07:** `ADMIN` tạo/sửa danh mục kèm file ảnh upload thành công lên Cloudinary; ảnh cũ được thay thế an toàn khi cập nhật.
- **FR-08:** Thao tác `DELETE /admin/categories/{id}` thực hiện soft-delete (`deleted_at`), không làm lỗi hiển thị tên danh mục trên các phiên đấu giá/đơn hàng lịch sử đã tạo trước đó.
- **FR-09:** Khi `ADMIN` duyệt hoặc từ chối phiên đấu giá tại `MOD-03`, trạng thái `Product` tương ứng được đồng bộ sang `APPROVED` hoặc `REJECTED`.

---

## 4. Danh mục Quy tắc Nghiệp vụ Áp dụng

| Mã BR | Tên quy tắc | Vai trò trong `MOD-02` |
| :--- | :--- | :--- |
| [BR-07](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Ngưỡng phê duyệt tự động phiên | Đồng bộ trạng thái duyệt sang `Product` |
| [BR-08](./00-tong-quan.md#42-nh%C3%B3m-catalog-t%E1%BA%A1o--duy%E1%BB%87t-phi%C3%AAn-%C4%91%E1%BA%A5u-gi%C3%A1) | Giới hạn chỉnh sửa trước giờ mở phiên | Chỉ cho phép sửa thông tin `Product` khi phiên chưa `ACTIVE`/`CLOSED` |
| [BR-23](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Không Xóa Cứng (Soft-Delete) | `DELETE /admin/categories/{id}` giữ toàn vẹn lịch sử sản phẩm |
| [BR-24](./00-tong-quan.md#46-nh%C3%B3m-th%C3%B4ng-b%C3%A1o-b%E1%BA%A3o-m%E1%BA%ADt-soft-delete--audit) | Bắt buộc ghi Audit Log | Mọi thay đổi danh mục & kiểm duyệt sản phẩm |

---

## 5. Ràng buộc Phi chức năng & Audit Log

### 5.1. Ràng buộc Phi chức năng Đặc thù
- Cache danh sách danh mục công khai trên Redis (`NFR-02`) và tự động invalidate cache khi `ADMIN` tạo/sửa/soft-delete danh mục.
- Kích thước file upload ảnh tối đa `10MB` mỗi ảnh; phản hồi danh mục `< 200ms` (`NFR-01`).

### 5.2. Danh mục Sự kiện Ghi Audit Log (`MOD-07`)

| Sự kiện | Actor | Dữ liệu `before / after` cần lưu |
| :--- | :---: | :--- |
| `CATEGORY_CREATED` / `UPDATED` | `ADMIN` | `name`, `parentId`, `imageUrl` trước & sau |
| `CATEGORY_SOFT_DELETED` | `ADMIN` | `categoryId`, `deleted_at`, `deleted_by` |
| `PRODUCT_REVIEWED` | `ADMIN` | `productId`, `status`: `PENDING → APPROVED/REJECTED` |

---

## 6. Liên kết Điều hướng Giao diện & Tài liệu Liên quan

### 6.1. Bản đồ Route Frontend

| Đường dẫn URL | Tên trang | Vai trò |
| :--- | :--- | :--- |
| `/`, `/auctions` | Trang chủ & Danh sách phiên lọc theo danh mục | `GUEST`, `USER`, `ADMIN` |
| `/auctions/create` | Form tạo tài sản + phiên đấu giá (`relist_id` hỗ trợ đăng lại) | `USER_SELLER` |
| `/admin/categories` | Quản lý danh mục & `AdminCategoryModal` | `ADMIN` |

### 6.2. Tài liệu Liên quan
- [rbac.md](./rbac.md) — Quyền danh mục & sản phẩm
- [03-auction-bidding.md](./03-auction-bidding.md) — Vòng đời phiên đấu giá gắn với `Product`

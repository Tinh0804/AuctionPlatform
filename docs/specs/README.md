# Đặc tả Nghiệp vụ Auction Platform (`v2.0 To-Be Target`)

> [!IMPORTANT]
> Toàn bộ **17 tài liệu đặc tả nghiệp vụ (`v2.0`)** của **Auction Platform** đã được lưu trữ và quản lý tập trung trên **Google NotebookLM** để phục vụ AI coding agents và nhóm phát triển tra cứu theo ngữ cảnh tức thời (không lưu bản sao từng file trong repo).
>
> - **URL NotebookLM:** [Auction Platform — Business Specifications](https://notebook.google.com/notebook/2839fe57-1272-416f-be14-419a6967a377)
> - **ID Notebook:** `2839fe57-1272-416f-be14-419a6967a377`
> - **MCP Server:** `gemini-notebook-mcp` (cấu hình trong [.mcp.json](../../.mcp.json))
> - **Định vị pháp lý (v2.0):** Sàn TMĐT Đấu giá Trực tuyến C2C/B2C & Ký quỹ Escrow (tuân thủ NĐ 52/2013, NĐ 85/2021, NĐ 52/2024, NĐ 13/2023/NĐ-CP, NĐ 123/2020 — *không* thuộc phạm vi đấu giá tài sản công/BĐS theo Luật ĐGTS 2024).

---

## 1. Nguồn Sự Thật Nghiệp vụ (Single Source of Business Truth)

Khi phân tích hoặc phát triển tính năng, AI coding agents truy xuất trực tiếp các nguồn tài liệu trên NotebookLM bằng `notebook_query` / `notebook_get` (mặc định **read-only**).

> [!NOTE]
> Các tài liệu trên NotebookLM mô tả **chuẩn mục tiêu `v2.0` (`To-Be Production-Ready`)** với hệ thống mã `MOD-01..MOD-13`, `BR-01..BR-42`, `NFR-01..NFR-16`, `ADR-01..ADR-18`. Khi làm việc trên mã nguồn hiện tại (`As-Is`: `6` bounded contexts trong `Backend/.../modules/`), agent cần phân biệt rõ tính năng đang vận hành vs hạng mục mở rộng To-Be chưa triển khai.

### 1.1. Tài liệu Nền tảng & Phân hệ Đang Triển khai (`Backend/src/.../modules/`)

| Nhóm Nghiệp vụ / Tính năng | Nguồn Tài liệu trên NotebookLM (`v2.0`) | Phân hệ / Thư mục Tương ứng |
| :--- | :--- | :--- |
| **Chỉ mục gốc, Định vị pháp lý C2C/B2C, Bản đồ 13 Module, 12 Nguyên tắc Thiết kế** | `README.md` | Toàn hệ thống |
| **Kiến trúc Modular Monolith + Hexagonal/DDD, DAG 13 module, 5 Luồng E2E, `BR-01..42`, `NFR-01..16`** | `00-tong-quan.md` | Toàn hệ thống |
| **Phân quyền 3 tầng (10 Vai trò gồm 6 vai trò nội bộ, ABAC/Ownership, Maker–Checker)** | `rbac.md` | Security & mọi `modules/*` |
| **Nhật ký rà soát & 18 Quyết định Kiến trúc (`ADR-01..18`: đợt 1 + đợt 2 v2.0)** | `_REVIEW-NOTES.md` | Tham chiếu chéo với `docs/adr/` |
| **Auth, JWT/Redis Blacklist, Individual/Business KYC (`OCR + Liveness`), PII NĐ 13, Uy tín (`MOD-01`)** | `01-auth-identity.md` | `Backend/.../modules/identity` |
| **Danh mục, Thuộc tính động (`JSONB`), Sản phẩm `DRAFT`/Media & Compliance/COA (`MOD-02`)** | `02-catalog-product.md` | `Backend/.../modules/product` |
| **Vòng đời phiên, Proxy Bidding, Bounded Anti-Snipe, Buy Now & Second Chance 70/30 (`MOD-03`)** | `03-auction-bidding.md` | `Backend/.../modules/auction` |
| **Tài khoản Ký quỹ (NĐ 52/2024), VNPay/MoMo/VietQR VA, Idempotent IPN, Order & Escrow (`MOD-04`)** | `04-wallet-payment-escrow.md` | `Backend/.../modules/payment` |
| **Khiếu nại đơn hàng, Tự thương lượng 48h, RMA, Trọng tài 4 phương án & Phúc thẩm (`MOD-05`)** | `05-dispute-resolution.md` | `Backend/.../modules/dispute` |
| **Thông báo đa kênh (`In-App`, `Email`, `SMS/ZNS`, `Push`) & WebSocket STOMP Re-sync (`MOD-06`)** | `06-notification-realtime.md` | `Backend/.../modules/notification` |
| **Dashboard KPI Đấu giá & Nhật ký Kiểm toán WORM chống giả mạo (`MOD-07`)** | `07-analytics-audit-log.md` | `Backend/.../modules/auction` (Stats) & `analytics` + `audit` *(To-Be)* |

### 1.2. Tài liệu Phân hệ Mở rộng To-Be `v2.0` (Chưa triển khai Code)

| Nhóm Nghiệp vụ / Tính năng | Nguồn Tài liệu trên NotebookLM (`v2.0`) | Phân hệ Đề xuất (To-Be) |
| :--- | :--- | :--- |
| **Pháp lý TMĐT, Quản lý Consent, Hợp đồng Điện tử PDF ký số, NĐ 13 PDPA & Thuế/VAT (`MOD-08`)** | `08-legal-compliance-contracts.md` | `modules/compliance` *(chưa tạo)* |
| **Risk Engine chống Shill Bidding (<100ms), AML/KYC Tiers, Kiểm định COA & Blacklist (`MOD-09`)** | `09-fraud-risk-moderation.md` | `modules/risk` *(chưa tạo)* |
| **Webhook ĐVVC (GHN/GHTK/VTP/DHL), Bảo hiểm >= 20M, Local Handover QR+OTP, SLA 72h & RMA (`MOD-10`)** | `10-shipping-logistics-fulfillment.md` | `modules/fulfillment` *(chưa tạo)* |
| **Full-Text Search tiếng Việt, Watchlist, Saved Search, Public Q&A chống lách sàn & Storefront (`MOD-11`)** | `11-engagement-discovery-qa.md` | `modules/discovery` *(chưa tạo)* |
| **Sổ cái Kép (`DEBIT == CREDIT`), FeeEngine, Payout Maker–Checker & Đối soát T+0/T+1 (`MOD-12`)** | `12-finance-accounting-reconciliation.md` | `modules/accounting` *(chưa tạo)* |
| **Quản trị 6 vai trò nội bộ, Maker–Checker, Circuit Breaker bù Downtime, DR/BCP & Data Dictionary (`MOD-13`)** | `13-operations-dr-internal-rbac.md` | `modules/operations` *(chưa tạo)* |

---

## 2. Quy định Kết nối MCP & Đồng bộ Nghiệp vụ (Spec Sync)

- **Nguyên tắc truy cập MCP:** AI agent mặc định chỉ **đọc/tra cứu** từ notebook `2839fe57-1272-416f-be14-419a6967a377` qua `gemini-notebook-mcp`. Tuyệt đối không tự ý thêm, sửa, đổi tên hoặc xoá nguồn trên NotebookLM (`source_add`, `source_delete`, `source_rename`, `notebook_delete`, `notebook_rename`) khi chưa có yêu cầu trực tiếp từ người dùng.
- **Bảo mật & Fallback:** Không lưu cookie, token phiên đăng nhập hay query tài khoản cục bộ (`?authuser=...`) vào Git. Nếu `gemini-notebook-mcp` lỗi xác thực hoặc offline, báo người dùng xác thực lại và không cố vượt kiểm soát truy cập.
- **Quy trình chống lệch nghiệp vụ:** Mọi thay đổi làm biến động quy tắc kinh doanh (`BR-xx`), chính sách giá/phí/cọc, hạn thanh toán, RBAC hoặc hợp đồng lỗi bắt buộc phải:
  1. Ghi nhận bản ghi **Before/After** tại [`docs/update/`](../update/README.md) (theo mẫu [`_template.md`](../update/_template.md)) trong cùng commit với mã nguồn.
  2. Đối chiếu/cập nhật đặc tả tương ứng trên NotebookLM `2839fe57-1272-416f-be14-419a6967a377` (chỉ thực hiện qua MCP khi người dùng yêu cầu).
  3. Cập nhật lại bảng ánh xạ ở mục `1` của file này nếu phát sinh module/tài liệu mới.

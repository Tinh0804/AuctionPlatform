
---

### Quy trình tạo Bộ Tài liệu Đặc tả Markdown chuẩn hóa cho NotebookLM
- **Ngày**: 2026-12-13
- **Task**: Sinh bộ tài liệu `docs/specs/` (Đợt 1 + Đợt 2)
- **Chi tiết**:
  1. Quét thực tế REST Controllers, Request/Response DTO, `ErrorCode`, `SecurityConfig` và `AppRoutes` để bám sát domain.
  2. Chốt scope qua `/grill-me` (To-Be vs As-Is, phân chia module, thư mục xuất) và khóa understanding trong `/plan`.
  3. Sinh trước `README.md` + `00-tong-quan.md` (Glossary, Mermaid E2E, `BR-xx`, `NFR-xx`) để duyệt format, rồi sinh `rbac.md`, `_REVIEW-NOTES.md` và 7 file module 6 mục.
  4. Chạy script Python kiểm tra 100% link `./*.md`, đủ 6 đề mục chuẩn và tính liên tục của `BR`/`US`/`FR`.
- **Files liên quan**: `docs/specs/01-auth-identity.md`, `docs/specs/03-auction-bidding.md`, `docs/specs/04-wallet-payment-escrow.md`, `docs/specs/07-analytics-audit-log.md`

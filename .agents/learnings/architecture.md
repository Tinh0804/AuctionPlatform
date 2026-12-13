
---

### Cấu trúc Bộ Đặc tả Hệ thống Module hóa (To-Be) & Chuẩn Tài chính Escrow
- **Ngày**: 2026-12-13
- **Task**: Xây dựng 11 file đặc tả chuẩn To-Be cho Auction Platform tại `docs/specs/`
- **Chi tiết**:
  - Phân tách bộ spec thành 4 file lõi (`README.md`, `00-tong-quan.md`, `rbac.md`, `_REVIEW-NOTES.md`) và 7 module (`01`–`07`) với mã tra cứu thống nhất `BR-xx`, `NFR-xx`, `US-xx`, `UC-xx`, `FR-xx`, `ADR-xx`.
  - Tách bạch hành vi `WalletStatus.FROZEN`: chặn giao dịch chủ động (`freezeBalance`, `deductBalance`) nhưng giữ mở luồng settlement/refund (`unfreezeBalance`, `deductFrozenBalance`, `addBalance`) để không kẹt đơn đối tác.
  - Khấu trừ `platformFee` trực tiếp từ `frozen_balance` và hạch toán về Ví Admin hệ thống qua `UserPort.findAdminUser()`.
- **Files liên quan**: `docs/specs/README.md`, `docs/specs/00-tong-quan.md`, `docs/specs/rbac.md`, `docs/specs/_REVIEW-NOTES.md`

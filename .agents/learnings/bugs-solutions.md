
---

### Lỗi `ClassCastException: Enum cannot be cast to [B` với Hibernate 6 `NAMED_ENUM`
- **Ngày**: 2026-12-13
- **Task**: Cài đặt DB Sweeper (`AuctionLifecycleScheduler` + `processAllStuckEntities`)
- **Chi tiết**:
  - **Root cause**: Khi entity dùng `@JdbcTypeCode(SqlTypes.NAMED_ENUM)` (ví dụ `AuctionEntity.status`), Hibernate 6.5 trên H2 PostgreSQL mode rơi vào `VarbinaryJdbcType` khi bind derived query (`findByStatusInAndStartTimeBefore`) hoặc JPQL `WHERE a.status = :status` / `IN :statuses`.
  - **Cách fix**: Dùng JPQL `CAST(a.status AS String) = :status` và truyền `status.name()` (duyệt từng status nhỏ thay vì `IN`), tương thích cả PostgreSQL ENUM thực tế lẫn H2 `create-drop` test.
- **Files liên quan**: `Backend/src/main/java/com/ecommerce/auctionplatform/modules/auction/infrastructure/persistence/repository/AuctionJpaRepository.java`, `AuctionRecordJpaRepository.java`

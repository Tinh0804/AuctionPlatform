package com.ecommerce.auctionplatform.shared.domain.model;

import java.util.List;

/**
 * Kết quả phân trang thuần Domain dành riêng cho các Domain Repository Port.
 * Tầng Application chuyển đổi {@code PageResult} sang {@code PaginatedResult} khi trả dữ liệu ra ngoài.
 */
public record PageResult<T>(
        List<T> items,
        int pageNumber,
        int pageSize,
        long totalElements
) {
    public PageResult {
        items = List.copyOf(items);
    }
}

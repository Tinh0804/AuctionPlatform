package com.ecommerce.auctionplatform.shared.application.pagination;

import java.util.List;

public record PaginatedResult<T>(
        List<T> items,
        PaginationMeta meta
) {
    public static <T> PaginatedResult<T> of(List<T> items, int page, int limit, long total) {
        return new PaginatedResult<>(List.copyOf(items), PaginationMeta.of(page, limit, total));
    }

    public <R> PaginatedResult<R> map(java.util.function.Function<T, R> mapper) {
        List<R> mappedItems = items != null ? items.stream().map(mapper).toList() : List.of();
        return new PaginatedResult<>(mappedItems, meta);
    }
}

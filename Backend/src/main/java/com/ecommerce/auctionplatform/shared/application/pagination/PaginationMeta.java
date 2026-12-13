package com.ecommerce.auctionplatform.shared.application.pagination;

public record PaginationMeta(
        int page,
        int limit,
        long total,
        int totalPages,
        boolean hasNextPage,
        boolean hasPreviousPage
) {
    public static PaginationMeta of(int page, int limit, long total) {
        int totalPages = limit > 0 ? (int) Math.ceil((double) total / limit) : 0;
        boolean hasNextPage = page < totalPages;
        boolean hasPreviousPage = page > 1;
        return new PaginationMeta(page, limit, total, totalPages, hasNextPage, hasPreviousPage);
    }
}

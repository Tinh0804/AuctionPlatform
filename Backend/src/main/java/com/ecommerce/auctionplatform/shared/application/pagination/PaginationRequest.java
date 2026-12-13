package com.ecommerce.auctionplatform.shared.application.pagination;

public record PaginationRequest(
        Integer page,
        Integer limit,
        String sortBy,
        Boolean ascending
) {
    public PaginationRequest {
        page = (page == null || page < 1) ? PaginationConstants.DEFAULT_PAGE : page;
        limit = (limit == null || limit < 1) ? PaginationConstants.DEFAULT_PAGE_SIZE : limit;
        limit = Math.min(limit, PaginationConstants.MAX_PAGE_SIZE);
        sortBy = sortBy == null || sortBy.isBlank() ? "createdAt" : sortBy;
        ascending = ascending != null && ascending;
    }
}

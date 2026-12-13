package com.ecommerce.auctionplatform.modules.product.presentation.dto.response;

import java.util.UUID;

public record CategoryResponse(
        UUID id,
        String name,
        String description,
        Long productCount,
        String imageUrl
) {
}

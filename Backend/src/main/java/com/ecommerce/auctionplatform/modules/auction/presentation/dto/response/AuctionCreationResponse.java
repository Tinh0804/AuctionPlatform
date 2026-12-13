package com.ecommerce.auctionplatform.modules.auction.presentation.dto.response;

import java.util.UUID;

public record AuctionCreationResponse(UUID auctionId, String message) {
}

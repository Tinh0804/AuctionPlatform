package com.ecommerce.auctionplatform.modules.auction.application.dto.response;

import lombok.Builder;

@Builder
public record AuctionImageResponse(String url, Boolean isCover) {
}

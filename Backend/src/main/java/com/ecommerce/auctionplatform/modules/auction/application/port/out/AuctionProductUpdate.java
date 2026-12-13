package com.ecommerce.auctionplatform.modules.auction.application.port.out;

import java.util.UUID;

public record AuctionProductUpdate(
        String name,
        String origin,
        String condition,
        String manufactureYear,
        UUID categoryId
) {
}

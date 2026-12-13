package com.ecommerce.auctionplatform.modules.identity.application.port.out;

public record OAuth2UserProfile(
        String provider,
        String email,
        String name,
        String picture
) {
}

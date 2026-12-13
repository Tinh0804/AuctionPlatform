package com.ecommerce.auctionplatform.modules.identity.presentation.dto.response;

public record AuthenticationResponse(
        String token,
        String refreshToken,
        AccountResponse account
) {
}

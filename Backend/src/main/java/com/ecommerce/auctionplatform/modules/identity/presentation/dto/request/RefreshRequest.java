package com.ecommerce.auctionplatform.modules.identity.presentation.dto.request;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequest(@NotBlank String token, @NotBlank String refreshToken) {
}

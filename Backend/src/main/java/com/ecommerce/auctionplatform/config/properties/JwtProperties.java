package com.ecommerce.auctionplatform.config.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "jwt")
@Validated
public record JwtProperties(
        @NotBlank(message = "JWT signerKey không được để trống")
        String signerKey,

        @Positive(message = "JWT valid-duration phải là số dương")
        long validDuration,

        @Positive(message = "JWT refreshable-duration phải là số dương")
        long refreshableDuration
) {
    public JwtProperties {
        if (validDuration <= 0) validDuration = 3600;
        if (refreshableDuration <= 0) refreshableDuration = 36000;
    }
}

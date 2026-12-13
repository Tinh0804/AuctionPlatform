package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.seed.admin")
@Validated
public record SeedAdminProperties(
        String username,
        String password,
        String phone,
        String email
) {
}

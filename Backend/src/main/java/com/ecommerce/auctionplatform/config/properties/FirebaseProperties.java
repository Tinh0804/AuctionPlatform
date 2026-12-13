package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.firebase")
@Validated
public record FirebaseProperties(
        boolean enabled,
        String configPath
) {
    public FirebaseProperties {
        if (configPath == null) configPath = "";
    }
}

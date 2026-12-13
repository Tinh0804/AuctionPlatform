package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.fptai")
@Validated
public record FptKycProperties(
        String key
) {
    public FptKycProperties {
        if (key == null) key = "";
    }
}

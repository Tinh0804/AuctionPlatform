package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "cloudinary")
@Validated
public record CloudinaryProperties(
        String cloudName,
        String apiKey,
        String apiSecret,
        String folderPrefix
) {
    public CloudinaryProperties {
        if (cloudName == null) cloudName = "";
        if (apiKey == null) apiKey = "";
        if (apiSecret == null) apiSecret = "";
        if (folderPrefix == null || folderPrefix.isBlank()) folderPrefix = "AuctionPlatform";
    }
}

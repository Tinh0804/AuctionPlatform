package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(
        Integer deductScore,
        Integer daysToExpire
) {
    public AppProperties {
        if (deductScore == null) deductScore = 20;
        if (daysToExpire == null) daysToExpire = 7;
    }
}

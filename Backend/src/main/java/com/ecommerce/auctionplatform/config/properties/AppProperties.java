package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.ConstructorBinding;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(
        Integer deductScore,
        Integer daysToExpire,
        BigDecimal autoApprovePriceThreshold,
        Integer paymentDeadlineHours,
        Integer antiSnipeWindowMinutes,
        BigDecimal platformFeeRate
) {
    @ConstructorBinding
    public AppProperties {
        if (deductScore == null) deductScore = 20;
        if (daysToExpire == null) daysToExpire = 7;
        if (autoApprovePriceThreshold == null) autoApprovePriceThreshold = new BigDecimal("50000000");
        if (paymentDeadlineHours == null) paymentDeadlineHours = 48;
        if (antiSnipeWindowMinutes == null) antiSnipeWindowMinutes = 5;
        if (platformFeeRate == null) platformFeeRate = new BigDecimal("0.05");
    }

    public AppProperties(Integer deductScore, Integer daysToExpire) {
        this(deductScore, daysToExpire, null, null, null, null);
    }
}

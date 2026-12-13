package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "momo")
@Validated
public record MoMoProperties(
        String partnerCode,
        String accessKey,
        String secretKey,
        String apiUrl,
        String returnUrl,
        String notifyUrl,
        String requestType
) {
    public MoMoProperties {
        if (partnerCode == null) partnerCode = "";
        if (accessKey == null) accessKey = "";
        if (secretKey == null) secretKey = "";
        if (apiUrl == null) apiUrl = "";
        if (returnUrl == null) returnUrl = "";
        if (notifyUrl == null) notifyUrl = "";
        if (requestType == null || requestType.isBlank()) requestType = "captureWallet";
    }
}

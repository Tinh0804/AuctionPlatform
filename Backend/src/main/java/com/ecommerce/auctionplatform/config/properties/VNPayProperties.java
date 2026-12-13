package com.ecommerce.auctionplatform.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "vnpay")
@Validated
public record VNPayProperties(
        String tmnCode,
        String hashSecret,
        String apiUrl,
        String returnUrl,
        String version,
        String command,
        String orderType,
        String timeZoneId
) {
    public VNPayProperties {
        if (tmnCode == null) tmnCode = "";
        if (hashSecret == null) hashSecret = "";
        if (apiUrl == null) apiUrl = "";
        if (returnUrl == null) returnUrl = "";
        if (version == null || version.isBlank()) version = "2.1.0";
        if (command == null || command.isBlank()) command = "pay";
        if (orderType == null || orderType.isBlank()) orderType = "other";
        if (timeZoneId == null || timeZoneId.isBlank()) timeZoneId = "SE Asia Standard Time";
    }
}

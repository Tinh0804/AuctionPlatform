package com.ecommerce.auctionplatform.modules.notification.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum NotificationDomainErrorCode implements DomainErrorCode {
    NOTIFICATION_NOT_FOUND("Notification not found", 404);

    private final String message;
    private final int httpStatus;

    NotificationDomainErrorCode(String message, int httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }
}

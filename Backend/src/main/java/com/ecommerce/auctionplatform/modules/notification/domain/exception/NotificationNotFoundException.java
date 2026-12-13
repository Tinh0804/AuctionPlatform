package com.ecommerce.auctionplatform.modules.notification.domain.exception;

import com.ecommerce.auctionplatform.modules.notification.domain.enums.NotificationDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class NotificationNotFoundException extends DomainException {
    public NotificationNotFoundException() {
        super(NotificationDomainErrorCode.NOTIFICATION_NOT_FOUND);
    }
}

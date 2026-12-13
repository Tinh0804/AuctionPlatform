package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class InvalidPinException extends DomainException {
    public InvalidPinException() {
        super(PaymentDomainErrorCode.INVALID_PIN);
    }
}

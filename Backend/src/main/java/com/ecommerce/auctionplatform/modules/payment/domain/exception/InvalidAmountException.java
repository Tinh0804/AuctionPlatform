package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class InvalidAmountException extends DomainException {
    public InvalidAmountException() {
        super(PaymentDomainErrorCode.INVALID_AMOUNT);
    }
}

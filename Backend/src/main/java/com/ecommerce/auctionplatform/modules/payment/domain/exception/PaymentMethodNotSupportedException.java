package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class PaymentMethodNotSupportedException extends DomainException {
    public PaymentMethodNotSupportedException() {
        super(PaymentDomainErrorCode.PAYMENT_METHOD_NOT_SUPPORTED);
    }
}

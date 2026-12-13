package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class OrderNotFoundException extends DomainException {
    public OrderNotFoundException() {
        super(PaymentDomainErrorCode.ORDER_NOT_FOUND);
    }
}

package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class OrderAlreadyReviewedException extends DomainException {
    public OrderAlreadyReviewedException() {
        super(PaymentDomainErrorCode.ORDER_ALREADY_REVIEWED);
    }
}

package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class OrderNotEligibleForReviewException extends DomainException {
    public OrderNotEligibleForReviewException() {
        super(PaymentDomainErrorCode.ORDER_NOT_ELIGIBLE_FOR_REVIEW);
    }
}

package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class OrderNotEligibleForDisputeException extends DomainException {
    public OrderNotEligibleForDisputeException() {
        super(DisputeDomainErrorCode.ORDER_NOT_ELIGIBLE_FOR_DISPUTE);
    }
}

package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class InvalidDisputeOutcomeException extends DomainException {
    public InvalidDisputeOutcomeException() {
        super(DisputeDomainErrorCode.INVALID_DISPUTE_OUTCOME);
    }
}

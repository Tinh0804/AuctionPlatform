package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class DisputeNotFoundException extends DomainException {
    public DisputeNotFoundException() {
        super(DisputeDomainErrorCode.DISPUTE_NOT_FOUND);
    }
}

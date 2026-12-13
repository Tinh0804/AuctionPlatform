package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class DisputeAlreadyResolvedException extends DomainException {
    public DisputeAlreadyResolvedException() {
        super(DisputeDomainErrorCode.DISPUTE_ALREADY_RESOLVED);
    }
}

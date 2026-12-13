package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class DisputeExpiredException extends DomainException {
    public DisputeExpiredException() {
        super(DisputeDomainErrorCode.DISPUTE_EXPIRED);
    }
}

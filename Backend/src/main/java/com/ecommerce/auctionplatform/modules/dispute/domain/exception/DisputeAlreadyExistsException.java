package com.ecommerce.auctionplatform.modules.dispute.domain.exception;

import com.ecommerce.auctionplatform.modules.dispute.domain.enums.DisputeDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class DisputeAlreadyExistsException extends DomainException {
    public DisputeAlreadyExistsException() {
        super(DisputeDomainErrorCode.DISPUTE_ALREADY_EXISTS);
    }
}

package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class LowReputationException extends DomainException {
    public LowReputationException() {
        super(IdentityDomainErrorCode.LOW_REPUTATION);
    }
}

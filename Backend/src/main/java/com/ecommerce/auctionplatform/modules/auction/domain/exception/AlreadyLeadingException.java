package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AlreadyLeadingException extends DomainException {
    public AlreadyLeadingException() {
        super(AuctionDomainErrorCode.ALREADY_LEADING);
    }
}

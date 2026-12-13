package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AuctionNotActiveException extends DomainException {
    public AuctionNotActiveException() {
        super(AuctionDomainErrorCode.AUCTION_NOT_ACTIVE);
    }
}

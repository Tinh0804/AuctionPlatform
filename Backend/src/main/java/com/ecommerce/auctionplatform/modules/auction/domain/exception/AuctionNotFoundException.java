package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AuctionNotFoundException extends DomainException {
    public AuctionNotFoundException() {
        super(AuctionDomainErrorCode.AUCTION_NOT_FOUND);
    }
}

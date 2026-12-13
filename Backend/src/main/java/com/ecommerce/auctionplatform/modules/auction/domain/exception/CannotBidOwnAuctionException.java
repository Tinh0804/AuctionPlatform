package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class CannotBidOwnAuctionException extends DomainException {
    public CannotBidOwnAuctionException() {
        super(AuctionDomainErrorCode.CANNOT_BID_OWN_AUCTION);
    }
}

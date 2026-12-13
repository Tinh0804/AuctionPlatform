package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class NotAuctionOwnerException extends DomainException {
    public NotAuctionOwnerException() {
        super(AuctionDomainErrorCode.NOT_AUCTION_OWNER);
    }
}

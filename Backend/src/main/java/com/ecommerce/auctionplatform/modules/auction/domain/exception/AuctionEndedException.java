package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AuctionEndedException extends DomainException {
    public AuctionEndedException() {
        super(AuctionDomainErrorCode.AUCTION_ENDED);
    }
}

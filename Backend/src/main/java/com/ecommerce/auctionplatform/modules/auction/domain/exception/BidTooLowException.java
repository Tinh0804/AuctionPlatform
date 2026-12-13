package com.ecommerce.auctionplatform.modules.auction.domain.exception;

import com.ecommerce.auctionplatform.modules.auction.domain.enums.AuctionDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class BidTooLowException extends DomainException {
    public BidTooLowException() {
        super(AuctionDomainErrorCode.BID_TOO_LOW);
    }
}

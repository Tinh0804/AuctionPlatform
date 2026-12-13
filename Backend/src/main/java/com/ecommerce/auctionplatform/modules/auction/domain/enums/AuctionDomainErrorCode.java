package com.ecommerce.auctionplatform.modules.auction.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum AuctionDomainErrorCode implements DomainErrorCode {
    ALREADY_LEADING("Bạn đang dẫn đầu phiên đấu giá này", 400, 1025),
    AUCTION_CANNOT_BE_CANCELLED("Active auction cannot be cancelled by this operation", 400, null),
    AUCTION_CANNOT_BE_EDITED("Active or closed auction cannot be edited", 400, null),
    AUCTION_ENDED("Auction has already ended", 400, null),
    AUCTION_NOT_ACTIVE("Auction is not active", 400, null),
    AUCTION_NOT_FOUND("Auction not found", 404, null),
    BID_TOO_LOW("Bid amount is too low", 400, null),
    CANNOT_BID_OWN_AUCTION("You cannot bid on your own auction", 400, 1014),
    INVALID_AUCTION_TRANSITION("Invalid auction state transition", 400, null),
    NOT_AUCTION_OWNER("User is not the owner of the auction", 403, null);

    private final String message;
    private final int httpStatus;
    private final Integer businessCode;

    AuctionDomainErrorCode(String message, int httpStatus, Integer businessCode) {
        this.message = message;
        this.httpStatus = httpStatus;
        this.businessCode = businessCode;
    }
}

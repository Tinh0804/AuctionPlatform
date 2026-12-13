package com.ecommerce.auctionplatform.modules.dispute.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum DisputeDomainErrorCode implements DomainErrorCode {
    DISPUTE_ALREADY_EXISTS("An active dispute already exists for this order", 400),
    DISPUTE_ALREADY_RESOLVED("Dispute has already been resolved", 400),
    DISPUTE_EXPIRED("Dispute period has expired", 400),
    DISPUTE_NOT_FOUND("Dispute not found", 404),
    INVALID_DISPUTE_OUTCOME("Invalid dispute outcome", 400),
    ORDER_NOT_ELIGIBLE_FOR_DISPUTE("Order is not eligible for dispute", 400);

    private final String message;
    private final int httpStatus;

    DisputeDomainErrorCode(String message, int httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }
}

package com.ecommerce.auctionplatform.modules.payment.domain.enums;

public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL,
    AUCTION_DEPOSIT,
    AUCTION_DEPOSIT_REFUND,
    AUCTION_DEPOSIT_FORFEIT,
    AUCTION_PAYMENT,
    ORDER_PAYMENT,
    PLATFORM_FEE,
    CANCELLATION_FEE,
    ESCROW_HOLD,
    ESCROW_RELEASE,
    DISPUTE_REFUND
}

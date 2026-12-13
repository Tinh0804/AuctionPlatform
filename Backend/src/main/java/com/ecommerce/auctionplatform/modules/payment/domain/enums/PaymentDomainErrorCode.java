package com.ecommerce.auctionplatform.modules.payment.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum PaymentDomainErrorCode implements DomainErrorCode {
    INSUFFICIENT_BALANCE("Insufficient balance", 400),
    INVALID_AMOUNT("Invalid amount", 400),
    INVALID_ORDER_TRANSITION("Invalid order state transition", 400),
    INVALID_PIN("Invalid PIN", 400),
    ORDER_ALREADY_REVIEWED("Order has already been reviewed", 400),
    ORDER_NOT_ELIGIBLE_FOR_REVIEW("Order is not eligible for review", 400),
    ORDER_NOT_FOUND("Order not found", 404),
    PAYMENT_METHOD_NOT_SUPPORTED("Payment method not supported", 400),
    TRANSACTION_NOT_FOUND("Transaction not found", 404),
    WALLET_FROZEN("Wallet is frozen", 403),
    WALLET_NOT_FOUND("Wallet not found", 404),
    WALLET_PIN_NOT_SET("Wallet PIN is not set", 400),
    WALLET_PIN_WRONG("Wallet PIN is incorrect", 400);

    private final String message;
    private final int httpStatus;

    PaymentDomainErrorCode(String message, int httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }
}

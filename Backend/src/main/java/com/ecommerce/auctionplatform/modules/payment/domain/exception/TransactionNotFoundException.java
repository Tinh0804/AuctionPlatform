package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class TransactionNotFoundException extends DomainException {
    public TransactionNotFoundException() {
        super(PaymentDomainErrorCode.TRANSACTION_NOT_FOUND);
    }
}

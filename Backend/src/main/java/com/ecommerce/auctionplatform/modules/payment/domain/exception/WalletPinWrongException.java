package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class WalletPinWrongException extends DomainException {
    public WalletPinWrongException() {
        super(PaymentDomainErrorCode.WALLET_PIN_WRONG);
    }
}

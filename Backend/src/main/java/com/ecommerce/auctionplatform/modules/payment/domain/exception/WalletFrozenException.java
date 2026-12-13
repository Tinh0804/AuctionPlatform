package com.ecommerce.auctionplatform.modules.payment.domain.exception;

import com.ecommerce.auctionplatform.modules.payment.domain.enums.PaymentDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class WalletFrozenException extends DomainException {
    public WalletFrozenException() {
        super(PaymentDomainErrorCode.WALLET_FROZEN);
    }
}

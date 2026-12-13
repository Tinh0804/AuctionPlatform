package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AccountInactiveException extends DomainException {
    public AccountInactiveException() {
        super(IdentityDomainErrorCode.ACCOUNT_INACTIVE);
    }
}

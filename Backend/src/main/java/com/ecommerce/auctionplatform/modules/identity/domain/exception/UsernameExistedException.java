package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class UsernameExistedException extends DomainException {
    public UsernameExistedException() {
        super(IdentityDomainErrorCode.USERNAME_EXISTED);
    }
}

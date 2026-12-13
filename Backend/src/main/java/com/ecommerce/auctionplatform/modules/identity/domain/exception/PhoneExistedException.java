package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class PhoneExistedException extends DomainException {
    public PhoneExistedException() {
        super(IdentityDomainErrorCode.PHONE_EXISTED);
    }
}

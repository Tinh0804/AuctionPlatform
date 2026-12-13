package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class EmailExistedException extends DomainException {
    public EmailExistedException() {
        super(IdentityDomainErrorCode.EMAIL_EXISTED);
    }
}

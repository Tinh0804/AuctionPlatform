package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class InvalidEkycImageException extends DomainException {
    public InvalidEkycImageException() {
        super(IdentityDomainErrorCode.INVALID_EKYC_IMAGE);
    }
}

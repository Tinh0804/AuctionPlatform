package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class EkycIdNotFoundException extends DomainException {
    public EkycIdNotFoundException() {
        super(IdentityDomainErrorCode.EKYC_ID_NOT_FOUND);
    }
}

package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class AddressNotFoundException extends DomainException {
    public AddressNotFoundException() {
        super(IdentityDomainErrorCode.ADDRESS_NOT_FOUND);
    }
}

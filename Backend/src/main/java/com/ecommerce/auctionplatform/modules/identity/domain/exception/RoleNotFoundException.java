package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class RoleNotFoundException extends DomainException {
    public RoleNotFoundException() {
        super(IdentityDomainErrorCode.ROLE_NOT_FOUND);
    }
}

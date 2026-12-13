package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class RoleNotExistsException extends DomainException {
    public RoleNotExistsException() {
        super(IdentityDomainErrorCode.ROLE_NOT_EXISTS);
    }
}

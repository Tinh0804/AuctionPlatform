package com.ecommerce.auctionplatform.modules.identity.domain.exception;

import com.ecommerce.auctionplatform.modules.identity.domain.enums.IdentityDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class UserOrPasswordIncorrectException extends DomainException {
    public UserOrPasswordIncorrectException() {
        super(IdentityDomainErrorCode.USER_OR_PASSWORD_INCORRECT);
    }
}

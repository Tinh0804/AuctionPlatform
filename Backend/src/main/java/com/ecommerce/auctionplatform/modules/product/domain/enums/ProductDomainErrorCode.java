package com.ecommerce.auctionplatform.modules.product.domain.enums;

import com.ecommerce.auctionplatform.shared.domain.enums.DomainErrorCode;
import lombok.Getter;

@Getter
public enum ProductDomainErrorCode implements DomainErrorCode {
    CATEGORY_NOT_FOUND("Category not found", 404);

    private final String message;
    private final int httpStatus;

    ProductDomainErrorCode(String message, int httpStatus) {
        this.message = message;
        this.httpStatus = httpStatus;
    }
}

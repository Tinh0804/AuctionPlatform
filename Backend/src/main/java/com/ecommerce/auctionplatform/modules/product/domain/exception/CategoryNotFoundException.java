package com.ecommerce.auctionplatform.modules.product.domain.exception;

import com.ecommerce.auctionplatform.modules.product.domain.enums.ProductDomainErrorCode;
import com.ecommerce.auctionplatform.shared.domain.exception.DomainException;

public class CategoryNotFoundException extends DomainException {
    public CategoryNotFoundException() {
        super(ProductDomainErrorCode.CATEGORY_NOT_FOUND);
    }
}

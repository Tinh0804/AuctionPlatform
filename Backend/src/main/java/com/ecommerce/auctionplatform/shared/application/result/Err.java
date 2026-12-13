package com.ecommerce.auctionplatform.shared.application.result;

public record Err<T, E>(E error) implements Result<T, E> {
    
    @Override
    public boolean isOk() {
        return false;
    }
}

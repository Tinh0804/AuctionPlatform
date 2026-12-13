package com.ecommerce.auctionplatform.shared.application.result;

public record Ok<T, E>(T value) implements Result<T, E> {
    
    @Override
    public boolean isOk() {
        return true;
    }
}

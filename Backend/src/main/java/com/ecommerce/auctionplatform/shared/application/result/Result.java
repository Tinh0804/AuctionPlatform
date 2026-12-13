package com.ecommerce.auctionplatform.shared.application.result;

public sealed interface Result<T, E> permits Ok, Err {

    boolean isOk();

    default T value() {
        if (this instanceof Ok<T, E> ok) {
            return ok.value();
        }
        throw new IllegalStateException("Result is not Ok");
    }

    default E error() {
        if (this instanceof Err<T, E> err) {
            return err.error();
        }
        throw new IllegalStateException("Result is not Err");
    }

    static <T, E> Ok<T, E> ok(T value) {
        return new Ok<>(value);
    }

    static <T, E> Err<T, E> err(E error) {
        return new Err<>(error);
    }
}

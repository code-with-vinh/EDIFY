package com.edify.api.currency;

public class InsufficientCurrencyException extends RuntimeException {
    public InsufficientCurrencyException(String message) {
        super(message);
    }
}

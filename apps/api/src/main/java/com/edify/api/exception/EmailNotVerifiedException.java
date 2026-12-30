package com.edify.api.exception;

/** Thrown when an action requires a verified email but the account is not yet verified. */
public class EmailNotVerifiedException extends RuntimeException {

    public EmailNotVerifiedException(String message) {
        super(message);
    }
}

package com.edify.api.exception;

public class StateConflictException extends RuntimeException {

    public StateConflictException(String message) {
        super(message);
    }
}

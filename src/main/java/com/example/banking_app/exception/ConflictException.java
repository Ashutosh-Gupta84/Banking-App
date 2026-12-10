package com.example.banking_app.exception;

/** The request clashes with the current state (HTTP 409), e.g. a username that is taken. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}

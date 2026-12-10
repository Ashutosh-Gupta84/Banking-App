package com.ashutosh.banking.exception;

/** Wrong username or password (HTTP 401). */
public class UnauthorizedException extends RuntimeException {
    public UnauthorizedException(String message) {
        super(message);
    }
}

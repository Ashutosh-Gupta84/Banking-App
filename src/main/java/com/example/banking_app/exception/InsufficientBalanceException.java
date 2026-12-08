package com.example.banking_app.exception;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(Long id) {
        super("Insufficient balance in account " + id);
    }
}

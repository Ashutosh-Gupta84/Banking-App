package com.ashutosh.banking.exception;

public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(Long id) {
        super("Insufficient balance in account " + id);
    }
}

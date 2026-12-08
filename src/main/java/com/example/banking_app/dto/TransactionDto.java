package com.example.banking_app.dto;

import com.example.banking_app.entity.Transaction;
import com.example.banking_app.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionDto(Long id, TransactionType type, BigDecimal amount, BigDecimal balanceAfter,
                             Long relatedAccountId, LocalDateTime timestamp) {

    public static TransactionDto from(Transaction t) {
        return new TransactionDto(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(),
                t.getRelatedAccountId(), t.getTimestamp());
    }
}

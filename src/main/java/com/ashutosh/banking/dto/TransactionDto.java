package com.ashutosh.banking.dto;

import com.ashutosh.banking.entity.Transaction;
import com.ashutosh.banking.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionDto(Long id, TransactionType type, BigDecimal amount, BigDecimal balanceAfter,
                             Long relatedAccountId, LocalDateTime timestamp) {

    public static TransactionDto from(Transaction t) {
        return new TransactionDto(t.getId(), t.getType(), t.getAmount(), t.getBalanceAfter(),
                t.getRelatedAccountId(), t.getTimestamp());
    }
}

package com.example.banking_app.dto;

import com.example.banking_app.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * One page of an account statement. The totals cover every transaction in the date range,
 * whatever page or type filter is requested.
 */
public record StatementDto(Long accountId, String accountHolderName, LocalDate from, LocalDate to,
                           TransactionType type, BigDecimal totalCredits, BigDecimal totalDebits,
                           BigDecimal netChange, int page, int size, long totalElements, int totalPages,
                           List<TransactionDto> transactions) {
}

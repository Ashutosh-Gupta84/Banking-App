package com.example.banking_app.dto;

import java.math.BigDecimal;

/** Request body for a transfer: { "fromAccountId": 1, "toAccountId": 2, "amount": 250.00 } */
public record TransferRequest(Long fromAccountId, Long toAccountId, BigDecimal amount) {
}

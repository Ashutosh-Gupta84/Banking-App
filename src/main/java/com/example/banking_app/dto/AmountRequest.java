package com.example.banking_app.dto;

import java.math.BigDecimal;

/** Request body for deposit and withdraw: { "amount": 500.00 } */
public record AmountRequest(BigDecimal amount) {
}

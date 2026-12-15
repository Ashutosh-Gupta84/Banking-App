package com.ashutosh.banking.dto;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Request body for deposit and withdraw: { "amount": 500.00 } */
public record AmountRequest(@NotNull @Positive @Digits(integer = 15, fraction = 2) BigDecimal amount) {
}

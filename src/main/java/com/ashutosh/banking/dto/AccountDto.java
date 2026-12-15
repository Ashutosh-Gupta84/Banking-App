package com.ashutosh.banking.dto;

import lombok.AllArgsConstructor;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AccountDto {
    private Long id;
    @NotBlank
    @Size(max = 100)
    private String accountHolderName;
    @PositiveOrZero
    @Digits(integer = 15, fraction = 2)
    private BigDecimal balance;
}

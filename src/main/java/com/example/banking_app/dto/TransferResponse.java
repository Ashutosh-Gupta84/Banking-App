package com.example.banking_app.dto;

/** Both accounts after a transfer. */
public record TransferResponse(AccountDto from, AccountDto to) {
}

package com.example.banking_app.service;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.dto.StatementDto;
import com.example.banking_app.dto.TransactionDto;
import com.example.banking_app.dto.TransferResponse;
import com.example.banking_app.entity.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface AccountService {
    AccountDto createAccount(AccountDto accountDto);

    /** Opens an account owned by the given user. */
    AccountDto createAccount(AccountDto accountDto, String ownerUsername);

    List<AccountDto> getAccountsOwnedBy(String ownerUsername);

    AccountDto getAccountById(Long id);

    AccountDto deposit(Long id, BigDecimal amount);

    AccountDto withdraw(Long id, BigDecimal amount);

    TransferResponse transfer(Long fromAccountId, Long toAccountId, BigDecimal amount);

    List<TransactionDto> getTransactions(Long accountId);

    /** Paged statement for a date range (inclusive), optionally filtered by transaction type. */
    StatementDto getStatement(Long accountId, LocalDate from, LocalDate to, TransactionType type, int page, int size);

    List<AccountDto> getAllAccounts();

    void deleteAccount(Long id);
}

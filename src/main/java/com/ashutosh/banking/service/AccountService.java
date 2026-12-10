package com.ashutosh.banking.service;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.dto.StatementDto;
import com.ashutosh.banking.dto.TransactionDto;
import com.ashutosh.banking.dto.TransferResponse;
import com.ashutosh.banking.entity.TransactionType;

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

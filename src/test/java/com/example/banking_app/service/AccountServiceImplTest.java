package com.example.banking_app.service;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.entity.Account;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.exception.InsufficientBalanceException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit tests for the account rules. No database needed. */
class AccountServiceImplTest {

    private AccountRepository repository;
    private AccountServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(AccountRepository.class);
        when(repository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        service = new AccountServiceImpl(repository);
    }

    private Account account(String balance) {
        Account account = new Account(1L, "Ravi", new BigDecimal(balance));
        when(repository.findById(1L)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    void depositAddsToBalance() {
        account("100.00");
        AccountDto result = service.deposit(1L, new BigDecimal("50.25"));
        assertThat(result.getBalance()).isEqualByComparingTo("150.25");
    }

    @Test
    void depositRejectsZeroOrNegativeAmount() {
        account("100.00");
        assertThatThrownBy(() -> service.deposit(1L, new BigDecimal("-5")))
                .isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.deposit(1L, BigDecimal.ZERO))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void depositRejectsMissingAmount() {
        account("100.00");
        assertThatThrownBy(() -> service.deposit(1L, null))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void withdrawSubtractsFromBalance() {
        account("100.00");
        AccountDto result = service.withdraw(1L, new BigDecimal("40"));
        assertThat(result.getBalance()).isEqualByComparingTo("60.00");
    }

    @Test
    void withdrawMoreThanBalanceFails() {
        account("100.00");
        assertThatThrownBy(() -> service.withdraw(1L, new BigDecimal("100.01")))
                .isInstanceOf(InsufficientBalanceException.class);
    }

    @Test
    void moneyMathHasNoRoundingErrors() {
        account("0.10");
        AccountDto result = service.deposit(1L, new BigDecimal("0.20"));
        assertThat(result.getBalance()).isEqualByComparingTo("0.30");
    }

    @Test
    void unknownAccountGivesNotFound() {
        when(repository.findById(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getAccountById(99L))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void createRequiresHolderName() {
        assertThatThrownBy(() -> service.createAccount(new AccountDto(null, "  ", BigDecimal.TEN)))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createRejectsNegativeOpeningBalance() {
        assertThatThrownBy(() -> service.createAccount(new AccountDto(null, "Ravi", new BigDecimal("-1"))))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void createIgnoresClientSuppliedId() {
        AccountDto result = service.createAccount(new AccountDto(42L, "Ravi", null));
        assertThat(result.getId()).isNull();
        assertThat(result.getBalance()).isEqualByComparingTo("0");
        verify(repository).save(any(Account.class));
    }
}

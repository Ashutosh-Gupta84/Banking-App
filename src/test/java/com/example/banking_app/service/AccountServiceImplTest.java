package com.example.banking_app.service;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.dto.TransferResponse;
import com.example.banking_app.entity.Account;
import com.example.banking_app.entity.Transaction;
import com.example.banking_app.entity.TransactionType;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.exception.InsufficientBalanceException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.repository.TransactionRepository;
import com.example.banking_app.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Unit tests for the account rules. No database needed. */
class AccountServiceImplTest {

    private AccountRepository repository;
    private TransactionRepository transactions;
    private AccountServiceImpl service;

    @BeforeEach
    void setUp() {
        repository = mock(AccountRepository.class);
        when(repository.save(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(repository.saveAndFlush(any(Account.class))).thenAnswer(invocation -> invocation.getArgument(0));
        transactions = mock(TransactionRepository.class);
        service = new AccountServiceImpl(repository, transactions);
    }

    private Account account(String balance) {
        return account(1L, balance);
    }

    private Account account(Long id, String balance) {
        Account account = new Account(id, "Holder " + id, new BigDecimal(balance));
        when(repository.findById(id)).thenReturn(Optional.of(account));
        return account;
    }

    @Test
    void transferMovesMoneyBetweenAccounts() {
        account(1L, "500.00");
        account(2L, "100.00");
        TransferResponse result = service.transfer(1L, 2L, new BigDecimal("150.50"));
        assertThat(result.from().getBalance()).isEqualByComparingTo("349.50");
        assertThat(result.to().getBalance()).isEqualByComparingTo("250.50");
    }

    @Test
    void transferRecordsBothSidesInHistory() {
        account(1L, "500.00");
        account(2L, "100.00");
        service.transfer(1L, 2L, new BigDecimal("50"));
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactions, times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(Transaction::getType)
                .containsExactly(TransactionType.TRANSFER_OUT, TransactionType.TRANSFER_IN);
        assertThat(captor.getAllValues().get(0).getRelatedAccountId()).isEqualTo(2L);
    }

    @Test
    void transferWithInsufficientBalanceFailsAndChangesNothing() {
        Account from = account(1L, "100.00");
        Account to = account(2L, "0.00");
        assertThatThrownBy(() -> service.transfer(1L, 2L, new BigDecimal("100.01")))
                .isInstanceOf(InsufficientBalanceException.class);
        assertThat(from.getBalance()).isEqualByComparingTo("100.00");
        assertThat(to.getBalance()).isEqualByComparingTo("0.00");
        verifyNoInteractions(transactions);
    }

    @Test
    void transferToSameAccountIsRejected() {
        assertThatThrownBy(() -> service.transfer(1L, 1L, BigDecimal.TEN))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void transferToUnknownAccountGivesNotFound() {
        account(1L, "100.00");
        when(repository.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.transfer(1L, 9L, BigDecimal.TEN))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void depositIsRecordedInHistory() {
        account("100.00");
        service.deposit(1L, new BigDecimal("25"));
        ArgumentCaptor<Transaction> captor = ArgumentCaptor.forClass(Transaction.class);
        verify(transactions).save(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo(TransactionType.DEPOSIT);
        assertThat(captor.getValue().getBalanceAfter()).isEqualByComparingTo("125.00");
    }

    @Test
    void historyForUnknownAccountGivesNotFound() {
        when(repository.findById(5L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getTransactions(5L))
                .isInstanceOf(AccountNotFoundException.class);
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

package com.example.banking_app.service;

import com.example.banking_app.dto.StatementDto;
import com.example.banking_app.entity.Account;
import com.example.banking_app.entity.Transaction;
import com.example.banking_app.entity.TransactionType;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.repository.TransactionRepository;
import com.example.banking_app.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Unit tests for the account statement. No database needed. */
class StatementServiceTest {

    private AccountRepository accounts;
    private TransactionRepository transactions;
    private AccountServiceImpl service;
    private Account account;

    @BeforeEach
    void setUp() {
        accounts = mock(AccountRepository.class);
        transactions = mock(TransactionRepository.class);
        service = new AccountServiceImpl(accounts, transactions);
        account = new Account(1L, "Ravi", new BigDecimal("1000.00"));
        when(accounts.findById(1L)).thenReturn(Optional.of(account));
    }

    @Test
    void statementReturnsPageAndTotals() {
        Transaction deposit = new Transaction(account, TransactionType.DEPOSIT, new BigDecimal("500.00"), null);
        when(transactions.findByAccountIdAndTimestampGreaterThanEqualAndTimestampLessThan(eq(1L), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of(deposit), PageRequest.of(0, 20), 1));
        when(transactions.sumAmount(eq(1L), argThat(t -> t.contains(TransactionType.DEPOSIT)), any(), any()))
                .thenReturn(new BigDecimal("500"));
        when(transactions.sumAmount(eq(1L), argThat(t -> t.contains(TransactionType.WITHDRAWAL)), any(), any()))
                .thenReturn(null); // no debits in the range

        StatementDto statement = service.getStatement(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, 0, 20);

        assertThat(statement.transactions()).hasSize(1);
        assertThat(statement.totalCredits()).isEqualByComparingTo("500.00");
        assertThat(statement.totalDebits()).isEqualByComparingTo("0.00");
        assertThat(statement.netChange()).isEqualByComparingTo("500.00");
        assertThat(statement.totalElements()).isEqualTo(1);
    }

    @Test
    void dateRangeIsInclusiveOfTheEndDate() {
        when(transactions.findByAccountIdAndTimestampGreaterThanEqualAndTimestampLessThan(anyLong(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        service.getStatement(1L, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 31), null, 0, 20);

        verify(transactions).findByAccountIdAndTimestampGreaterThanEqualAndTimestampLessThan(eq(1L),
                eq(LocalDateTime.of(2026, 1, 1, 0, 0)), eq(LocalDateTime.of(2026, 2, 1, 0, 0)), any(Pageable.class));
    }

    @Test
    void typeFilterUsesTheTypedQuery() {
        when(transactions.findByAccountIdAndTypeAndTimestampGreaterThanEqualAndTimestampLessThan(anyLong(), any(), any(), any(), any()))
                .thenReturn(new PageImpl<>(List.of()));

        StatementDto statement = service.getStatement(1L, null, null, TransactionType.WITHDRAWAL, 0, 20);

        assertThat(statement.type()).isEqualTo(TransactionType.WITHDRAWAL);
        assertThat(statement.to()).isEqualTo(LocalDate.now());
        assertThat(statement.from()).isEqualTo(LocalDate.now().minusDays(30));
        verify(transactions).findByAccountIdAndTypeAndTimestampGreaterThanEqualAndTimestampLessThan(
                eq(1L), eq(TransactionType.WITHDRAWAL), any(), any(), any());
    }

    @Test
    void rejectsFromAfterTo() {
        assertThatThrownBy(() -> service.getStatement(1L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 1), null, 0, 20))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsBadPaging() {
        assertThatThrownBy(() -> service.getStatement(1L, null, null, null, -1, 20)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.getStatement(1L, null, null, null, 0, 0)).isInstanceOf(InvalidRequestException.class);
        assertThatThrownBy(() -> service.getStatement(1L, null, null, null, 0, 101)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void unknownAccountIsNotFound() {
        when(accounts.findById(9L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.getStatement(9L, null, null, null, 0, 20)).isInstanceOf(AccountNotFoundException.class);
    }
}

package com.example.banking_app.service.impl;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.dto.TransactionDto;
import com.example.banking_app.dto.TransferResponse;
import com.example.banking_app.entity.Account;
import com.example.banking_app.entity.Transaction;
import com.example.banking_app.entity.TransactionType;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.exception.InsufficientBalanceException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.mapper.AccountMapper;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.repository.TransactionRepository;
import com.example.banking_app.service.AccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountServiceImpl(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public AccountDto createAccount(AccountDto accountDto) {
        if (accountDto == null) {
            throw new InvalidRequestException("Request body is required");
        }
        String name = accountDto.getAccountHolderName() == null ? "" : accountDto.getAccountHolderName().trim();
        if (name.isEmpty()) {
            throw new InvalidRequestException("accountHolderName is required");
        }
        BigDecimal openingBalance = accountDto.getBalance() == null ? BigDecimal.ZERO : accountDto.getBalance();
        if (openingBalance.signum() < 0) {
            throw new InvalidRequestException("Opening balance cannot be negative");
        }

        // Ignore any id sent by the client; the database assigns it.
        Account account = new Account(null, name, toMoney(openingBalance));
        return AccountMapper.mapToAccountDto(accountRepository.save(account));
    }

    @Override
    public AccountDto getAccountById(Long id) {
        return AccountMapper.mapToAccountDto(findAccount(id));
    }

    @Override
    @Transactional
    public AccountDto deposit(Long id, BigDecimal amount) {
        BigDecimal value = requirePositive(amount);
        Account account = findAccount(id);
        account.setBalance(account.getBalance().add(value));
        Account saved = accountRepository.save(account);
        transactionRepository.save(new Transaction(saved, TransactionType.DEPOSIT, value, null));
        return AccountMapper.mapToAccountDto(saved);
    }

    @Override
    @Transactional
    public AccountDto withdraw(Long id, BigDecimal amount) {
        BigDecimal value = requirePositive(amount);
        Account account = findAccount(id);
        if (account.getBalance().compareTo(value) < 0) {
            throw new InsufficientBalanceException(id);
        }
        account.setBalance(account.getBalance().subtract(value));
        Account saved = accountRepository.save(account);
        transactionRepository.save(new Transaction(saved, TransactionType.WITHDRAWAL, value, null));
        return AccountMapper.mapToAccountDto(saved);
    }

    @Override
    @Transactional
    public TransferResponse transfer(Long fromAccountId, Long toAccountId, BigDecimal amount) {
        if (fromAccountId == null || toAccountId == null) {
            throw new InvalidRequestException("fromAccountId and toAccountId are required");
        }
        if (fromAccountId.equals(toAccountId)) {
            throw new InvalidRequestException("Cannot transfer to the same account");
        }
        BigDecimal value = requirePositive(amount);
        Account from = findAccount(fromAccountId);
        Account to = findAccount(toAccountId);
        if (from.getBalance().compareTo(value) < 0) {
            throw new InsufficientBalanceException(fromAccountId);
        }

        from.setBalance(from.getBalance().subtract(value));
        to.setBalance(to.getBalance().add(value));
        Account savedFrom = accountRepository.save(from);
        Account savedTo = accountRepository.save(to);
        transactionRepository.save(new Transaction(savedFrom, TransactionType.TRANSFER_OUT, value, toAccountId));
        transactionRepository.save(new Transaction(savedTo, TransactionType.TRANSFER_IN, value, fromAccountId));

        return new TransferResponse(AccountMapper.mapToAccountDto(savedFrom), AccountMapper.mapToAccountDto(savedTo));
    }

    @Override
    public List<TransactionDto> getTransactions(Long accountId) {
        findAccount(accountId); // 404 if the account doesn't exist
        return transactionRepository.findByAccountIdOrderByTimestampDescIdDesc(accountId).stream()
                .map(TransactionDto::from)
                .toList();
    }

    @Override
    public List<AccountDto> getAllAccounts() {
        return accountRepository.findAll().stream()
                .map(AccountMapper::mapToAccountDto)
                .toList();
    }

    @Override
    @Transactional
    public void deleteAccount(Long id) {
        Account account = findAccount(id);
        transactionRepository.deleteAll(transactionRepository.findByAccountIdOrderByTimestampDescIdDesc(id));
        accountRepository.delete(account);
    }

    private Account findAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    private static BigDecimal requirePositive(BigDecimal amount) {
        if (amount == null) {
            throw new InvalidRequestException("amount is required");
        }
        if (amount.signum() <= 0) {
            throw new InvalidRequestException("amount must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new InvalidRequestException("amount can have at most 2 decimal places");
        }
        return toMoney(amount);
    }

    private static BigDecimal toMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}

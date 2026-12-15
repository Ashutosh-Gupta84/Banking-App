package com.ashutosh.banking.service.impl;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.dto.StatementDto;
import com.ashutosh.banking.dto.TransactionDto;
import com.ashutosh.banking.dto.TransferResponse;
import com.ashutosh.banking.entity.Account;
import com.ashutosh.banking.entity.Transaction;
import com.ashutosh.banking.entity.TransactionType;
import com.ashutosh.banking.exception.AccountNotFoundException;
import com.ashutosh.banking.exception.InsufficientBalanceException;
import com.ashutosh.banking.exception.InvalidRequestException;
import com.ashutosh.banking.mapper.AccountMapper;
import com.ashutosh.banking.repository.AccountRepository;
import com.ashutosh.banking.repository.TransactionRepository;
import com.ashutosh.banking.service.AccountService;
import com.ashutosh.banking.service.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;

@Service
public class AccountServiceImpl implements AccountService {

    static final int DEFAULT_STATEMENT_DAYS = 30;
    static final int MAX_PAGE_SIZE = 100;
    private static final EnumSet<TransactionType> CREDITS = EnumSet.of(TransactionType.DEPOSIT, TransactionType.TRANSFER_IN);
    private static final EnumSet<TransactionType> DEBITS = EnumSet.of(TransactionType.WITHDRAWAL, TransactionType.TRANSFER_OUT);

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    public AccountServiceImpl(AccountRepository accountRepository, TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    @Override
    public AccountDto createAccount(AccountDto accountDto) {
        return createAccount(accountDto, null);
    }

    @Override
    public AccountDto createAccount(AccountDto accountDto, String ownerUsername) {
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
        account.setOwnerUsername(ownerUsername);
        Account saved = accountRepository.save(account);
        AuditLog.record("account.created id={} owner={} openingBalance={}", saved.getId(), ownerUsername, saved.getBalance());
        return AccountMapper.mapToAccountDto(saved);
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
        Account saved = updateBalance(account);
        transactionRepository.save(new Transaction(saved, TransactionType.DEPOSIT, value, null));
        AuditLog.record("deposit account={} amount={} balance={}", id, value, saved.getBalance());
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
        Account saved = updateBalance(account);
        transactionRepository.save(new Transaction(saved, TransactionType.WITHDRAWAL, value, null));
        AuditLog.record("withdrawal account={} amount={} balance={}", id, value, saved.getBalance());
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
        // Always update the lower account id first. Two opposite transfers (A to B and B to A)
        // then lock the rows in the same order and can't deadlock each other.
        Account savedFrom;
        Account savedTo;
        if (from.getId() < to.getId()) {
            savedFrom = updateBalance(from);
            savedTo = updateBalance(to);
        } else {
            savedTo = updateBalance(to);
            savedFrom = updateBalance(from);
        }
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
    @Transactional(readOnly = true)
    public StatementDto getStatement(Long accountId, LocalDate from, LocalDate to, TransactionType type, int page, int size) {
        Account account = findAccount(accountId);
        LocalDate end = to != null ? to : LocalDate.now();
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_STATEMENT_DAYS);
        if (start.isAfter(end)) {
            throw new InvalidRequestException("'from' must be on or before 'to'");
        }
        if (page < 0) {
            throw new InvalidRequestException("page cannot be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        LocalDateTime rangeStart = start.atStartOfDay();
        LocalDateTime rangeEnd = end.plusDays(1).atStartOfDay(); // 'to' is inclusive
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Order.desc("timestamp"), Sort.Order.desc("id")));
        Page<Transaction> result = type == null
                ? transactionRepository.findByAccountIdAndTimestampGreaterThanEqualAndTimestampLessThan(accountId, rangeStart, rangeEnd, pageable)
                : transactionRepository.findByAccountIdAndTypeAndTimestampGreaterThanEqualAndTimestampLessThan(accountId, type, rangeStart, rangeEnd, pageable);

        BigDecimal credits = toMoney(orZero(transactionRepository.sumAmount(accountId, CREDITS, rangeStart, rangeEnd)));
        BigDecimal debits = toMoney(orZero(transactionRepository.sumAmount(accountId, DEBITS, rangeStart, rangeEnd)));

        return new StatementDto(account.getId(), account.getAccountHolderName(), start, end, type,
                credits, debits, credits.subtract(debits), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages(),
                result.getContent().stream().map(TransactionDto::from).toList());
    }

    @Override
    public List<AccountDto> getAccountsOwnedBy(String ownerUsername) {
        return accountRepository.findByOwnerUsernameOrderByIdAsc(ownerUsername).stream()
                .map(AccountMapper::mapToAccountDto)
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
        AuditLog.record("account.deleted id={}", id);
    }

    /**
     * Writes the new balance straight away, before the history row is inserted. That takes the
     * row's write lock first; inserting the history row first would take a shared lock through the
     * foreign key, and two parallel requests holding shared locks would deadlock on MySQL.
     * The @Version check still rejects a stale update with an optimistic locking error.
     */
    private Account updateBalance(Account account) {
        return accountRepository.saveAndFlush(account);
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

    private static BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private static BigDecimal toMoney(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }
}

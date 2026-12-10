package com.example.banking_app.service;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.dto.TransferResponse;
import com.example.banking_app.entity.Account;
import com.example.banking_app.entity.TransferRecord;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.exception.ConflictException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.repository.TransferRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Transfers with an optional Idempotency-Key. If a client times out and retries with the same key,
 * it gets the original result back and the money moves only once.
 */
@Service
public class TransferService {

    static final int MAX_KEY_LENGTH = 100;

    private final AccountService accountService;
    private final AccountRepository accounts;
    private final TransferRecordRepository records;

    public TransferService(AccountService accountService, AccountRepository accounts, TransferRecordRepository records) {
        this.accountService = accountService;
        this.accounts = accounts;
        this.records = records;
    }

    @Transactional
    public TransferResponse transfer(String username, Long fromId, Long toId, BigDecimal amount, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return accountService.transfer(fromId, toId, amount);
        }
        String key = idempotencyKey.trim();
        if (key.length() > MAX_KEY_LENGTH) {
            throw new InvalidRequestException("Idempotency-Key can be at most " + MAX_KEY_LENGTH + " characters");
        }

        Optional<TransferRecord> earlier = records.findByUsernameAndIdempotencyKey(username, key);
        if (earlier.isPresent()) {
            TransferRecord record = earlier.get();
            if (amount == null || !record.sameRequest(fromId, toId, amount)) {
                throw new ConflictException("Idempotency-Key '" + key + "' was already used for a different transfer");
            }
            return replay(record);
        }

        TransferResponse result = accountService.transfer(fromId, toId, amount);
        // If two identical requests race, the unique (username, key) index rejects the second
        // insert and its whole transaction, including the money movement, is rolled back.
        records.save(new TransferRecord(username, key, fromId, toId, amount,
                result.from().getBalance(), result.to().getBalance()));
        return result;
    }

    /** Rebuilds the original response, with the balances as they were right after that transfer. */
    private TransferResponse replay(TransferRecord record) {
        return new TransferResponse(
                new AccountDto(record.getFromAccountId(), holderName(record.getFromAccountId()), record.getFromBalanceAfter()),
                new AccountDto(record.getToAccountId(), holderName(record.getToAccountId()), record.getToBalanceAfter()));
    }

    private String holderName(Long accountId) {
        return accounts.findById(accountId).map(Account::getAccountHolderName)
                .orElseThrow(() -> new AccountNotFoundException(accountId));
    }
}

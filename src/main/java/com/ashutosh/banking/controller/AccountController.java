package com.ashutosh.banking.controller;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.dto.AmountRequest;
import com.ashutosh.banking.dto.StatementDto;
import com.ashutosh.banking.dto.TransactionDto;
import com.ashutosh.banking.dto.TransferRequest;
import com.ashutosh.banking.dto.TransferResponse;
import com.ashutosh.banking.entity.TransactionType;
import com.ashutosh.banking.security.AccountAccess;
import com.ashutosh.banking.security.CurrentUser;
import com.ashutosh.banking.service.AccountService;
import com.ashutosh.banking.service.TransferService;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.Authentication;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
@SecurityRequirement(name = "bearer")
public class AccountController {

    private final AccountService accountService;
    private final TransferService transferService;
    private final AccountAccess access;

    public AccountController(AccountService accountService, TransferService transferService, AccountAccess access) {
        this.accountService = accountService;
        this.transferService = transferService;
        this.access = access;
    }

    // Create account: { "accountHolderName": "Ravi", "balance": 1000.00 }
    @PostMapping
    public ResponseEntity<AccountDto> addAccount(@Valid @RequestBody AccountDto accountDto, Authentication auth) {
        return new ResponseEntity<>(accountService.createAccount(accountDto, auth.getName()), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable Long id, Authentication auth) {
        access.check(id, CurrentUser.from(auth));
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    // Deposit: { "amount": 500.00 }
    @PutMapping("/{id}/deposit")
    public ResponseEntity<AccountDto> deposit(@PathVariable Long id, @Valid @RequestBody AmountRequest request, Authentication auth) {
        access.check(id, CurrentUser.from(auth));
        return ResponseEntity.ok(accountService.deposit(id, request.amount()));
    }

    // Withdraw: { "amount": 200.00 }
    @PutMapping("/{id}/withdraw")
    public ResponseEntity<AccountDto> withdraw(@PathVariable Long id, @Valid @RequestBody AmountRequest request, Authentication auth) {
        access.check(id, CurrentUser.from(auth));
        return ResponseEntity.ok(accountService.withdraw(id, request.amount()));
    }

    // Transfer: { "fromAccountId": 1, "toAccountId": 2, "amount": 250.00 }
    // You must own the "from" account; the "to" account can belong to anyone.
    // Send the same Idempotency-Key when retrying, and the money moves only once.
    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(
            @Valid @RequestBody TransferRequest request,
            @Parameter(description = "Any unique value, e.g. a UUID. Retries with the same key return the first result.")
            @RequestHeader(value = "Idempotency-Key", required = false) String idempotencyKey,
            Authentication auth) {
        if (request.fromAccountId() != null) {
            access.check(request.fromAccountId(), CurrentUser.from(auth));
        }
        return ResponseEntity.ok(transferService.transfer(auth.getName(), request.fromAccountId(),
                request.toAccountId(), request.amount(), idempotencyKey));
    }

    // Transaction history, newest first
    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDto>> getTransactions(@PathVariable Long id, Authentication auth) {
        access.check(id, CurrentUser.from(auth));
        return ResponseEntity.ok(accountService.getTransactions(id));
    }

    // Statement: /api/accounts/1/statement?from=2026-01-01&to=2026-01-31&type=DEPOSIT&page=0&size=20
    // Defaults: the last 30 days, all types, first page of 20.
    @GetMapping("/{id}/statement")
    public ResponseEntity<StatementDto> getStatement(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            Authentication auth) {
        access.check(id, CurrentUser.from(auth));
        return ResponseEntity.ok(accountService.getStatement(id, from, to, type, page, size));
    }

    // Customers see their own accounts; admins see every account.
    @GetMapping
    public ResponseEntity<List<AccountDto>> getAllAccounts(Authentication auth) {
        CurrentUser user = CurrentUser.from(auth);
        return ResponseEntity.ok(user.admin() ? accountService.getAllAccounts() : accountService.getAccountsOwnedBy(user.username()));
    }

    // Admins only (see SecurityConfig)
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable Long id) {
        accountService.deleteAccount(id);
        return ResponseEntity.ok(Map.of("message", "Account " + id + " deleted successfully"));
    }
}

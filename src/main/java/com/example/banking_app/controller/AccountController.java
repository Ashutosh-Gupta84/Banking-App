package com.example.banking_app.controller;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.dto.AmountRequest;
import com.example.banking_app.dto.StatementDto;
import com.example.banking_app.dto.TransactionDto;
import com.example.banking_app.dto.TransferRequest;
import com.example.banking_app.dto.TransferResponse;
import com.example.banking_app.entity.TransactionType;
import com.example.banking_app.service.AccountService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    // Create account: { "accountHolderName": "Ravi", "balance": 1000.00 }
    @PostMapping
    public ResponseEntity<AccountDto> addAccount(@RequestBody AccountDto accountDto) {
        return new ResponseEntity<>(accountService.createAccount(accountDto), HttpStatus.CREATED);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AccountDto> getAccountById(@PathVariable Long id) {
        return ResponseEntity.ok(accountService.getAccountById(id));
    }

    // Deposit: { "amount": 500.00 }
    @PutMapping("/{id}/deposit")
    public ResponseEntity<AccountDto> deposit(@PathVariable Long id, @RequestBody AmountRequest request) {
        return ResponseEntity.ok(accountService.deposit(id, request.amount()));
    }

    // Withdraw: { "amount": 200.00 }
    @PutMapping("/{id}/withdraw")
    public ResponseEntity<AccountDto> withdraw(@PathVariable Long id, @RequestBody AmountRequest request) {
        return ResponseEntity.ok(accountService.withdraw(id, request.amount()));
    }

    // Transfer: { "fromAccountId": 1, "toAccountId": 2, "amount": 250.00 }
    @PostMapping("/transfer")
    public ResponseEntity<TransferResponse> transfer(@RequestBody TransferRequest request) {
        return ResponseEntity.ok(accountService.transfer(request.fromAccountId(), request.toAccountId(), request.amount()));
    }

    // Transaction history, newest first
    @GetMapping("/{id}/transactions")
    public ResponseEntity<List<TransactionDto>> getTransactions(@PathVariable Long id) {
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
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(accountService.getStatement(id, from, to, type, page, size));
    }

    @GetMapping
    public ResponseEntity<List<AccountDto>> getAllAccounts() {
        return ResponseEntity.ok(accountService.getAllAccounts());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteAccount(@PathVariable Long id) {
        accountService.deleteAccount(id);
        return ResponseEntity.ok(Map.of("message", "Account " + id + " deleted successfully"));
    }
}

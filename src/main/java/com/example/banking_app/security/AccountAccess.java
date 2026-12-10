package com.example.banking_app.security;

import com.example.banking_app.entity.Account;
import com.example.banking_app.exception.AccountNotFoundException;
import com.example.banking_app.repository.AccountRepository;
import org.springframework.stereotype.Component;

/**
 * Customers may only use their own accounts; admins may use any. Someone else's account is
 * reported as "not found", so customers can't discover which account numbers exist.
 */
@Component
public class AccountAccess {

    private final AccountRepository accounts;

    public AccountAccess(AccountRepository accounts) {
        this.accounts = accounts;
    }

    public void check(Long accountId, CurrentUser user) {
        if (user.admin()) {
            return;
        }
        Account account = accounts.findById(accountId).orElseThrow(() -> new AccountNotFoundException(accountId));
        if (!user.username().equals(account.getOwnerUsername())) {
            throw new AccountNotFoundException(accountId);
        }
    }
}

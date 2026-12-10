package com.ashutosh.banking.mapper;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.entity.Account;

public final class AccountMapper {

    private AccountMapper() {
    }

    public static Account mapToAccount(AccountDto accountDto) {
        return new Account(
                accountDto.getId(),
                accountDto.getAccountHolderName(),
                accountDto.getBalance()
        );
    }

    public static AccountDto mapToAccountDto(Account account) {
        return new AccountDto(
                account.getId(),
                account.getAccountHolderName(),
                account.getBalance()
        );
    }
}

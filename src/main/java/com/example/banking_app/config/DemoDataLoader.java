package com.example.banking_app.config;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.service.AccountService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** Fills the in-memory database with sample accounts when running with the "demo" profile. */
@Component
@Profile("demo")
public class DemoDataLoader implements CommandLineRunner {

    private final AccountService accounts;

    public DemoDataLoader(AccountService accounts) {
        this.accounts = accounts;
    }

    @Override
    public void run(String... args) {
        Long ravi = open("Ravi Sharma", "25000.00");
        Long priya = open("Priya Verma", "12000.00");
        Long amit = open("Amit Patel", "5000.00");

        accounts.deposit(ravi, new BigDecimal("8000.00"));
        accounts.withdraw(ravi, new BigDecimal("2500.00"));
        accounts.transfer(ravi, priya, new BigDecimal("3000.00"));
        accounts.deposit(priya, new BigDecimal("1500.00"));
        accounts.transfer(priya, amit, new BigDecimal("1200.00"));
        accounts.withdraw(amit, new BigDecimal("700.00"));
    }

    private Long open(String name, String balance) {
        return accounts.createAccount(new AccountDto(null, name, new BigDecimal(balance))).getId();
    }
}

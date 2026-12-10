package com.example.banking_app.config;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.entity.AppUser;
import com.example.banking_app.repository.AppUserRepository;
import com.example.banking_app.service.AccountService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Fills the in-memory database when running with the "demo" profile:
 * a customer (demo / demo12345) with two accounts, an admin (admin / admin12345),
 * and two more customers to send money to.
 */
@Component
@Profile("demo")
public class DemoDataLoader implements CommandLineRunner {

    private final AccountService accounts;
    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public DemoDataLoader(AccountService accounts, AppUserRepository users, PasswordEncoder passwordEncoder) {
        this.accounts = accounts;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        user("demo", "demo12345", AppUser.Role.USER);
        user("admin", "admin12345", AppUser.Role.ADMIN);
        user("priya", "priya12345", AppUser.Role.USER);
        user("amit", "amit12345", AppUser.Role.USER);

        Long ravi = open("Ravi Sharma", "25000.00", "demo");
        Long raviSavings = open("Ravi Sharma (Savings)", "40000.00", "demo");
        Long priya = open("Priya Verma", "12000.00", "priya");
        Long amit = open("Amit Patel", "5000.00", "amit");

        accounts.deposit(ravi, new BigDecimal("8000.00"));
        accounts.withdraw(ravi, new BigDecimal("2500.00"));
        accounts.transfer(ravi, priya, new BigDecimal("3000.00"));
        accounts.transfer(raviSavings, ravi, new BigDecimal("5000.00"));
        accounts.deposit(priya, new BigDecimal("1500.00"));
        accounts.transfer(priya, amit, new BigDecimal("1200.00"));
        accounts.withdraw(amit, new BigDecimal("700.00"));
    }

    private void user(String username, String password, AppUser.Role role) {
        users.save(new AppUser(username, passwordEncoder.encode(password), role));
    }

    private Long open(String name, String balance, String owner) {
        return accounts.createAccount(new AccountDto(null, name, new BigDecimal(balance)), owner).getId();
    }
}

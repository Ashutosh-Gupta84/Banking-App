package com.example.banking_app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Table(name = "accounts")
@Entity
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_holder_name", nullable = false)
    private String accountHolderName;

    // BigDecimal avoids floating-point rounding errors with money
    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    /** Username of the customer who owns the account. Only the owner and admins can use it. */
    @Column(name = "owner_username", length = 50)
    private String ownerUsername;

    /**
     * Optimistic locking: every update bumps this number. If two requests change the same account at
     * once, the second one fails instead of silently overwriting the first one's balance.
     */
    @Version
    private Long version;

    public Account(Long id, String accountHolderName, BigDecimal balance) {
        this.id = id;
        this.accountHolderName = accountHolderName;
        this.balance = balance;
    }
}

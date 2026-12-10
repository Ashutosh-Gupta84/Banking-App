package com.example.banking_app.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Remembers each transfer made with an Idempotency-Key, so a retried request returns the first
 * result instead of moving the money twice. Keys are unique per user.
 */
@Getter
@NoArgsConstructor
@Entity
@Table(name = "transfer_records",
        uniqueConstraints = @UniqueConstraint(name = "uk_transfer_user_key", columnNames = {"username", "idempotency_key"}))
public class TransferRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String username;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "from_account_id", nullable = false)
    private Long fromAccountId;

    @Column(name = "to_account_id", nullable = false)
    private Long toAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(name = "from_balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal fromBalanceAfter;

    @Column(name = "to_balance_after", nullable = false, precision = 19, scale = 2)
    private BigDecimal toBalanceAfter;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    public TransferRecord(String username, String idempotencyKey, Long fromAccountId, Long toAccountId,
                          BigDecimal amount, BigDecimal fromBalanceAfter, BigDecimal toBalanceAfter) {
        this.username = username;
        this.idempotencyKey = idempotencyKey;
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.fromBalanceAfter = fromBalanceAfter;
        this.toBalanceAfter = toBalanceAfter;
        this.createdAt = LocalDateTime.now();
    }

    public boolean sameRequest(Long from, Long to, BigDecimal value) {
        return fromAccountId.equals(from) && toAccountId.equals(to) && amount.compareTo(value) == 0;
    }
}

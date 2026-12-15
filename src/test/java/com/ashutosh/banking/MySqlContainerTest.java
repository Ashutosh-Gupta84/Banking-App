package com.ashutosh.banking;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.service.AccountService;
import com.ashutosh.banking.service.TransferService;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Runs against a real MySQL 9.7 started by Testcontainers: the Flyway migrations, the locking and the
 * idempotent transfer all work on the production database engine, not only on H2.
 * Skipped automatically on machines without Docker; always runs in CI.
 */
@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class MySqlContainerTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:9.7");

    @Autowired
    private Flyway flyway;

    @Autowired
    private AccountService accounts;

    @Autowired
    private TransferService transfers;

    @Test
    void flywayMigrationsRanOnMySql() throws Exception {
        assertThat(flyway.info().applied()).isNotEmpty();
        assertThat(flyway.getConfiguration().getDataSource().getConnection().getMetaData().getDatabaseProductName())
                .isEqualTo("MySQL");
    }

    @Test
    void idempotentTransferMovesMoneyOnceOnMySql() {
        Long from = accounts.createAccount(new AccountDto(null, "Container From", new BigDecimal("500.00")), "tc").getId();
        Long to = accounts.createAccount(new AccountDto(null, "Container To", BigDecimal.ZERO), "tc").getId();

        transfers.transfer("tc", from, to, new BigDecimal("125.00"), "tc-key");
        transfers.transfer("tc", from, to, new BigDecimal("125.00"), "tc-key");

        assertThat(accounts.getAccountById(from).getBalance()).isEqualByComparingTo("375.00");
        assertThat(accounts.getAccountById(to).getBalance()).isEqualByComparingTo("125.00");
    }
}

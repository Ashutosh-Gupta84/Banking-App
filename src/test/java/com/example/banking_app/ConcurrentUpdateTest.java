package com.example.banking_app;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.entity.Account;
import com.example.banking_app.repository.AccountRepository;
import com.example.banking_app.service.AccountService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Optimistic locking: simultaneous updates never silently overwrite each other. */
@SpringBootTest
class ConcurrentUpdateTest {

    @Autowired
    private AccountService accounts;

    @Autowired
    private AccountRepository repository;

    @Test
    void staleCopyOfAnAccountCannotBeSaved() {
        Long id = accounts.createAccount(new AccountDto(null, "Stale", new BigDecimal("100.00"))).getId();
        Account first = repository.findById(id).orElseThrow();
        Account second = repository.findById(id).orElseThrow();

        first.setBalance(new BigDecimal("150.00"));
        repository.saveAndFlush(first);

        second.setBalance(new BigDecimal("999.00"));
        assertThatThrownBy(() -> repository.saveAndFlush(second))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        assertThat(accounts.getAccountById(id).getBalance()).isEqualByComparingTo("150.00");
    }

    @Test
    void parallelDepositsNeverLoseMoney() throws Exception {
        Long id = accounts.createAccount(new AccountDto(null, "Busy", new BigDecimal("0.00"))).getId();
        int threads = 8;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Boolean>> results = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            results.add(pool.submit(() -> {
                start.await();
                try {
                    accounts.deposit(id, new BigDecimal("10.00"));
                    return true;
                } catch (ConcurrencyFailureException conflict) {
                    return false; // refused with 409, the client would retry
                }
            }));
        }
        start.countDown();
        int succeeded = 0;
        for (Future<Boolean> result : results) {
            if (result.get(30, TimeUnit.SECONDS)) {
                succeeded++;
            }
        }
        pool.shutdown();

        // Every deposit that reported success is in the balance; none were overwritten.
        assertThat(succeeded).isPositive();
        assertThat(accounts.getAccountById(id).getBalance())
                .isEqualByComparingTo(new BigDecimal("10.00").multiply(BigDecimal.valueOf(succeeded)));
    }
}

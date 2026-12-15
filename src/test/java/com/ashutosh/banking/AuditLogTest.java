package com.ashutosh.banking;

import com.ashutosh.banking.dto.AccountDto;
import com.ashutosh.banking.exception.InsufficientBalanceException;
import com.ashutosh.banking.service.AccountService;
import com.ashutosh.banking.service.TransferService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Money movements are written to the audit log, but only once the transaction has committed. */
@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class AuditLogTest {

    @Autowired
    private AccountService accounts;

    @Autowired
    private TransferService transfers;

    @Test
    void committedTransferIsAudited(CapturedOutput output) {
        Long from = accounts.createAccount(new AccountDto(null, "Audit From", new BigDecimal("100.00")), "auditor").getId();
        Long to = accounts.createAccount(new AccountDto(null, "Audit To", BigDecimal.ZERO), "auditor").getId();

        transfers.transfer("auditor", from, to, new BigDecimal("40.00"), "audit-key-1");

        assertThat(output.getOut()).contains("transfer user=auditor key=audit-key-1 from=" + from + " to=" + to + " amount=40.00");
    }

    @Test
    void failedTransferIsNotAudited(CapturedOutput output) {
        Long from = accounts.createAccount(new AccountDto(null, "Poor", new BigDecimal("5.00")), "auditor").getId();
        Long to = accounts.createAccount(new AccountDto(null, "Rich", BigDecimal.ZERO), "auditor").getId();

        assertThatThrownBy(() -> transfers.transfer("auditor", from, to, new BigDecimal("50.00"), "audit-key-2"))
                .isInstanceOf(InsufficientBalanceException.class);

        assertThat(output.getOut()).doesNotContain("key=audit-key-2");
    }
}

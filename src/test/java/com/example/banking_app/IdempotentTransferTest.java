package com.example.banking_app;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Retrying a transfer with the same Idempotency-Key must not move the money twice. */
@SpringBootTest
class IdempotentTransferTest {

    private static final String USER = "idem-user";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AccountService accounts;

    private MockMvc mvc;
    private Long from;
    private Long to;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
        from = accounts.createAccount(new AccountDto(null, "Sender", new BigDecimal("1000.00")), USER).getId();
        to = accounts.createAccount(new AccountDto(null, "Receiver", new BigDecimal("0.00")), "someone-else").getId();
    }

    private ResultActions transfer(String key, String amount) throws Exception {
        var request = post("/api/accounts/transfer")
                .with(jwt().jwt(j -> j.subject(USER)).authorities(new SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fromAccountId\":" + from + ",\"toAccountId\":" + to + ",\"amount\":" + amount + "}");
        if (key != null) {
            request.header("Idempotency-Key", key);
        }
        return mvc.perform(request);
    }

    private BigDecimal balance(Long id) {
        return accounts.getAccountById(id).getBalance();
    }

    @Test
    void retryWithSameKeyReturnsFirstResultAndMovesMoneyOnce() throws Exception {
        String key = UUID.randomUUID().toString();
        transfer(key, "250.00").andExpect(status().isOk()).andExpect(jsonPath("$.from.balance").value(750.0));
        transfer(key, "250.00").andExpect(status().isOk()).andExpect(jsonPath("$.from.balance").value(750.0));
        transfer(key, "250").andExpect(status().isOk());

        assertThat(balance(from)).isEqualByComparingTo("750.00");
        assertThat(balance(to)).isEqualByComparingTo("250.00");
    }

    @Test
    void sameKeyForADifferentTransferIsRejected() throws Exception {
        String key = UUID.randomUUID().toString();
        transfer(key, "100.00").andExpect(status().isOk());
        transfer(key, "999.00").andExpect(status().isConflict());
        assertThat(balance(from)).isEqualByComparingTo("900.00");
    }

    @Test
    void withoutAKeyEveryRequestIsANewTransfer() throws Exception {
        transfer(null, "100.00").andExpect(status().isOk());
        transfer(null, "100.00").andExpect(status().isOk());
        assertThat(balance(from)).isEqualByComparingTo("800.00");
    }

    @Test
    void failedTransferDoesNotUseUpTheKey() throws Exception {
        String key = UUID.randomUUID().toString();
        transfer(key, "5000.00").andExpect(status().isBadRequest()); // not enough money
        transfer(key, "5000.00").andExpect(status().isBadRequest());
        assertThat(balance(from)).isEqualByComparingTo("1000.00");
    }
}

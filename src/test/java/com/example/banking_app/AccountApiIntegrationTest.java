package com.example.banking_app;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.math.BigDecimal;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** End-to-end API tests against an in-memory H2 database. */
@SpringBootTest
class AccountApiIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AccountService accounts;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        // These tests cover the banking rules, so they run as an admin who can use every account.
        // Login and ownership are covered in SecurityTest.
        mvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .defaultRequest(get("/").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .build();
    }

    private Long open(String name, String balance) {
        return accounts.createAccount(new AccountDto(null, name, new BigDecimal(balance))).getId();
    }

    @Test
    void transferThenStatementShowsBothSides() throws Exception {
        Long from = open("Asha", "1000.00");
        Long to = open("Vikram", "200.00");

        mvc.perform(post("/api/accounts/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":" + from + ",\"toAccountId\":" + to + ",\"amount\":250.00}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from.balance").value(750.0))
                .andExpect(jsonPath("$.to.balance").value(450.0));

        mvc.perform(get("/api/accounts/{id}/statement", from))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountHolderName").value("Asha"))
                .andExpect(jsonPath("$.totalDebits").value(250.0))
                .andExpect(jsonPath("$.totalCredits").value(0.0))
                .andExpect(jsonPath("$.transactions[0].type").value("TRANSFER_OUT"));

        mvc.perform(get("/api/accounts/{id}/statement", to).param("type", "TRANSFER_IN"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalCredits").value(250.0));
    }

    @Test
    void statementValidatesInput() throws Exception {
        Long id = open("Neha", "100.00");

        mvc.perform(get("/api/accounts/{id}/statement", id).param("from", "2026-02-01").param("to", "2026-01-01"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/accounts/{id}/statement", id).param("type", "NOT_A_TYPE"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/accounts/{id}/statement", 999_999))
                .andExpect(status().isNotFound());
    }

    @Test
    void insufficientBalanceIsRejected() throws Exception {
        Long id = open("Karan", "50.00");
        mvc.perform(put("/api/accounts/{id}/withdraw", id).contentType(MediaType.APPLICATION_JSON).content("{\"amount\":80.00}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rootRedirectsToApiDocs() throws Exception {
        mvc.perform(get("/")).andExpect(status().isFound()).andExpect(header().string("Location", "/swagger-ui.html"));
    }
}

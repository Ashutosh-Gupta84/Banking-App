package com.example.banking_app;

import com.example.banking_app.dto.AccountDto;
import com.example.banking_app.service.AccountService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Login with real tokens, and customers limited to their own accounts. */
@SpringBootTest
class SecurityTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private AccountService accounts;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private static String unique(String name) {
        return name + UUID.randomUUID().toString().substring(0, 8);
    }

    private static String body(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private static RequestPostProcessor customer(String username) {
        return jwt().jwt(j -> j.subject(username)).authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }

    private Long open(String owner, String balance) {
        return accounts.createAccount(new AccountDto(null, "Holder", new BigDecimal(balance)), owner).getId();
    }

    @Test
    void registerLoginAndUseTheToken() throws Exception {
        String username = unique("asha");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body(username, "secret123")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"));

        String login = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body(username, "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(login, "$.accessToken");

        mvc.perform(post("/api/accounts").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"accountHolderName\":\"Asha\",\"balance\":100}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/accounts").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].accountHolderName").value("Asha"));
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(jsonPath("$.username").value(username));
    }

    @Test
    void wrongPasswordAndDuplicateUsernameAreRejected() throws Exception {
        String username = unique("ravi");
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body(username, "secret123")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body(username, "another123")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body(username, "wrong-password")))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body(unique("x"), "short")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requestsWithoutATokenAreRefused() throws Exception {
        mvc.perform(get("/api/accounts")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/accounts").header("Authorization", "Bearer not-a-real-token")).andExpect(status().isUnauthorized());
    }

    @Test
    void publicPagesStayOpen() throws Exception {
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearer.scheme").value("bearer"));
    }

    @Test
    void customersCannotUseSomeoneElsesAccount() throws Exception {
        String owner = unique("owner");
        String other = unique("other");
        Long ownersAccount = open(owner, "500.00");
        Long othersAccount = open(other, "10.00");

        mvc.perform(get("/api/accounts/{id}", ownersAccount).with(customer(owner))).andExpect(status().isOk());
        mvc.perform(get("/api/accounts/{id}", ownersAccount).with(customer(other))).andExpect(status().isNotFound());
        mvc.perform(get("/api/accounts/{id}/statement", ownersAccount).with(customer(other))).andExpect(status().isNotFound());
        mvc.perform(put("/api/accounts/{id}/withdraw", ownersAccount).with(customer(other))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"amount\":100}"))
                .andExpect(status().isNotFound());
        // Taking money out of someone else's account by naming it as the source
        mvc.perform(post("/api/accounts/transfer").with(customer(other)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":" + ownersAccount + ",\"toAccountId\":" + othersAccount + ",\"amount\":100}"))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/accounts/{id}", ownersAccount).with(customer(owner)))
                .andExpect(jsonPath("$.balance").value(500.0));
    }

    @Test
    void customersCanSendMoneyToOthers() throws Exception {
        String sender = unique("sender");
        Long from = open(sender, "300.00");
        Long to = open(unique("receiver"), "0.00");
        mvc.perform(post("/api/accounts/transfer").with(customer(sender)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccountId\":" + from + ",\"toAccountId\":" + to + ",\"amount\":120}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.from.balance").value(180.0))
                .andExpect(jsonPath("$.to.balance").value(120.0));
    }

    @Test
    void onlyAdminsCanDeleteAccounts() throws Exception {
        String owner = unique("del");
        Long id = open(owner, "0.00");
        mvc.perform(delete("/api/accounts/{id}", id).with(customer(owner))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/accounts/{id}", id).with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))))
                .andExpect(status().isOk());
    }
}

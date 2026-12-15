package com.ashutosh.banking;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Request bodies are checked with Bean Validation; every invalid field is reported in a 400 response. */
@SpringBootTest
class ValidationTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    private ResultActions send(MockHttpServletRequestBuilder request, String json) throws Exception {
        return mvc.perform(request
                .with(jwt().jwt(j -> j.subject("validator")).authorities(new SimpleGrantedAuthority("ROLE_USER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Test
    void transferWithMissingAccountAndNegativeAmountListsBothFields() throws Exception {
        send(post("/api/accounts/transfer"), "{\"fromAccountId\":1,\"amount\":-5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.fieldErrors.toAccountId").exists())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
    }

    @Test
    void amountWithMoreThanTwoDecimalsIsRejected() throws Exception {
        send(put("/api/accounts/1/deposit"), "{\"amount\":10.999}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.amount").exists());
    }

    @Test
    void accountNeedsAHolderNameAndNoNegativeOpeningBalance() throws Exception {
        send(post("/api/accounts"), "{\"accountHolderName\":\"  \",\"balance\":-1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.accountHolderName").exists())
                .andExpect(jsonPath("$.fieldErrors.balance").exists());
    }

    @Test
    void loginWithBlankFieldsIsRejectedBeforeAnyLookup() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void validRequestsHaveNoFieldErrors() throws Exception {
        send(post("/api/accounts"), "{\"accountHolderName\":\"Valid Name\",\"balance\":10.50}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }
}

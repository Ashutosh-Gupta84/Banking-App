package com.example.banking_app.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI bankingOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Banking App API")
                .description("Accounts, deposits, withdrawals, fund transfers and transaction history")
                .version("1.0")
                .license(new License().name("MIT")));
    }
}

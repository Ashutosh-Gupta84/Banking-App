package com.example.banking_app.security;

import org.springframework.security.core.Authentication;

/** The logged-in user, read from the access token. */
public record CurrentUser(String username, boolean admin) {

    public static CurrentUser from(Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        return new CurrentUser(authentication.getName(), admin);
    }
}

package com.example.banking_app.dto;

/** Returned by login. Send the token as "Authorization: Bearer &lt;accessToken&gt;". */
public record TokenResponse(String accessToken, String tokenType, long expiresIn, String username, String role) {
}

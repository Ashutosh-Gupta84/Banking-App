package com.example.banking_app.dto;

/** Register or log in: { "username": "asha", "password": "secret123" } */
public record AuthRequest(String username, String password) {
}

package com.ashutosh.banking.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Register or log in: { "username": "asha", "password": "secret123" } */
public record AuthRequest(
        @NotBlank @Size(max = 30) String username,
        @NotBlank @Size(max = 100) String password) {
}

package com.example.banking_app.dto;

import java.time.LocalDateTime;

/** JSON body returned for every error. */
public record ErrorResponse(LocalDateTime timestamp, int status, String error, String message, String path) {
}

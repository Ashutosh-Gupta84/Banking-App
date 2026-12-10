package com.example.banking_app.controller;

import com.example.banking_app.dto.AuthRequest;
import com.example.banking_app.dto.TokenResponse;
import com.example.banking_app.dto.UserDto;
import com.example.banking_app.security.AuthService;
import com.example.banking_app.security.CurrentUser;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    // Register: { "username": "asha", "password": "secret123" }
    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@RequestBody AuthRequest request) {
        return new ResponseEntity<>(authService.register(request), HttpStatus.CREATED);
    }

    // Login: same body. Returns an access token to send as "Authorization: Bearer <token>".
    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@RequestBody AuthRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearer")
    public ResponseEntity<UserDto> me(Authentication auth) {
        CurrentUser user = CurrentUser.from(auth);
        return ResponseEntity.ok(new UserDto(user.username(), user.admin() ? "ADMIN" : "USER"));
    }
}

package com.example.banking_app.security;

import com.example.banking_app.dto.AuthRequest;
import com.example.banking_app.dto.TokenResponse;
import com.example.banking_app.dto.UserDto;
import com.example.banking_app.entity.AppUser;
import com.example.banking_app.exception.ConflictException;
import com.example.banking_app.exception.InvalidRequestException;
import com.example.banking_app.exception.UnauthorizedException;
import com.example.banking_app.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

@Service
public class AuthService {

    private static final Pattern USERNAME = Pattern.compile("[a-zA-Z0-9._-]{3,30}");
    private static final int MIN_PASSWORD = 8;

    private final AppUserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final Duration tokenLifetime;

    public AuthService(AppUserRepository users, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       @Value("${app.jwt.lifetime:PT1H}") Duration tokenLifetime) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.tokenLifetime = tokenLifetime;
    }

    /** Creates a customer (role USER). Admins are only created by the demo data or directly in the database. */
    @Transactional
    public UserDto register(AuthRequest request) {
        String username = request == null || request.username() == null ? "" : request.username().trim();
        String password = request == null || request.password() == null ? "" : request.password();
        if (!USERNAME.matcher(username).matches()) {
            throw new InvalidRequestException("username must be 3-30 letters, digits, '.', '_' or '-'");
        }
        if (password.length() < MIN_PASSWORD) {
            throw new InvalidRequestException("password must be at least " + MIN_PASSWORD + " characters");
        }
        if (users.existsByUsername(username)) {
            throw new ConflictException("Username '" + username + "' is already taken");
        }
        AppUser user = users.save(new AppUser(username, passwordEncoder.encode(password), AppUser.Role.USER));
        return new UserDto(user.getUsername(), user.getRole().name());
    }

    @Transactional(readOnly = true)
    public TokenResponse login(AuthRequest request) {
        String username = request == null || request.username() == null ? "" : request.username().trim();
        String password = request == null || request.password() == null ? "" : request.password();
        AppUser user = users.findByUsername(username)
                .filter(u -> passwordEncoder.matches(password, u.getPasswordHash()))
                // Same message for unknown user and wrong password, so usernames can't be probed.
                .orElseThrow(() -> new UnauthorizedException("Invalid username or password"));

        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("banking-app")
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(tokenLifetime))
                .claim("roles", List.of(user.getRole().name()))
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", tokenLifetime.toSeconds(), user.getUsername(), user.getRole().name());
    }
}

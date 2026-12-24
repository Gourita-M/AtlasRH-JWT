package org.example.atlasrh.service;

import org.example.atlasrh.dto.AuthResponseDTO;
import org.example.atlasrh.model.Employee;
import org.example.atlasrh.model.RefreshToken;
import org.example.atlasrh.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;

@Service
public class RefreshTokenServiceImpl implements RefreshTokenService {

    private final RefreshTokenRepository repository;
    private final JwtService jwtService;
    private final SecureRandom secureRandom = new SecureRandom();
    private final long expirationMs;
    private final Clock clock;

    public RefreshTokenServiceImpl(
            RefreshTokenRepository repository,
            JwtService jwtService,
            @Value("${refresh-token.expiration-ms:${REFRESH_TOKEN_EXPIRATION_MS:604800000}}") long expirationMs) {
        this(repository, jwtService, expirationMs, Clock.systemUTC());
    }

    RefreshTokenServiceImpl(RefreshTokenRepository repository, JwtService jwtService,
                            long expirationMs, Clock clock) {
        this.repository = repository;
        this.jwtService = jwtService;
        this.expirationMs = expirationMs;
        this.clock = clock;
    }

    @Override
    @Transactional
    public AuthResponseDTO createTokenPair(Employee employee) {
        RefreshToken refreshToken = persist(employee);
        UserDetails user = user(employee);
        return new AuthResponseDTO(jwtService.generateAccessToken(user), rawToken(refreshToken));
    }

    @Override
    @Transactional
    public AuthResponseDTO rotate(String rawToken) {
        RefreshToken stored = validate(rawToken);
        stored.setRevoked(true);
        repository.save(stored);

        RefreshToken replacement = persist(stored.getEmployee());
        return new AuthResponseDTO(
                jwtService.generateAccessToken(user(stored.getEmployee())),
                rawToken(replacement));
    }

    @Override
    @Transactional
    public void revoke(String rawToken) {
        repository.findByTokenHash(hash(rawToken)).ifPresent(token -> {
            token.setRevoked(true);
            repository.save(token);
        });
    }

    @Override
    @Transactional
    public RefreshToken persist(Employee employee) {
        String rawToken = generateRawToken();
        RefreshToken token = new RefreshToken();
        token.setTokenHash(hash(rawToken));
        token.setEmployee(employee);
        token.setExpiryDate(clock.instant().plusMillis(expirationMs));
        token.setCreatedAt(clock.instant());
        token.setRevoked(false);
        token.setRawToken(rawToken);
        return repository.save(token);
    }

    @Override
    @Transactional
    public RefreshToken validate(String rawToken) {
        RefreshToken token = repository.findByTokenHash(hash(rawToken))
                .orElseThrow(this::invalidRefreshToken);
        if (token.isRevoked() || token.getExpiryDate().isBefore(clock.instant())) {
            throw invalidRefreshToken();
        }
        return token;
    }

    private String generateRawToken() {
        byte[] bytes = new byte[64];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hash(String rawToken) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (Exception ex) {
            throw new IllegalStateException("SHA-256 is unavailable", ex);
        }
    }

    private String rawToken(RefreshToken stored) {
        return stored.getRawToken();
    }

    private UserDetails user(Employee employee) {
        return User.withUsername(employee.getEmail())
                .password(employee.getPassword())
                .roles(employee.getRole().name())
                .build();
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid or expired refresh token");
    }
}

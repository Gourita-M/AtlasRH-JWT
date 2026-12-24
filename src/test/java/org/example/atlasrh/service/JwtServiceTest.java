package org.example.atlasrh.service;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtServiceTest {

    private final Clock clock = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);
    private final JwtService service = new JwtService(
            "atlasrh-test-only-secret-at-least-32-chars",
            60_000,
            clock);

    @Test
    void generatesAndValidatesAccessToken() {
        UserDetails user = User.withUsername("employee@example.com")
                .password("password")
                .roles("EMPLOYEE")
                .build();

        String token = service.generateAccessToken(user);

        assertEquals("employee@example.com", service.extractUsername(token));
        assertTrue(service.isTokenValid(token, user));
    }
}

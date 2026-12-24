package org.example.atlasrh.service;

import org.example.atlasrh.model.Employee;
import org.example.atlasrh.model.RefreshToken;
import org.example.atlasrh.repository.RefreshTokenRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RefreshTokenServiceTest {

    private final RefreshTokenRepository repository = mock(RefreshTokenRepository.class);
    private final JwtService jwtService = new JwtService(
            "atlasrh-test-only-secret-at-least-32-chars",
            60_000,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));
    private final RefreshTokenServiceImpl service = new RefreshTokenServiceImpl(
            repository,
            jwtService,
            604800000,
            Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC));

    @Test
    void persistsHashedOpaqueRefreshToken() {
        Employee employee = new Employee();
        employee.setEmail("employee@example.com");
        employee.setPassword("encoded");
        when(repository.save(any(RefreshToken.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RefreshToken token = service.persist(employee);

        assertNotNull(token.getTokenHash());
        assertFalse(token.getTokenHash().contains(":"));
        assertTrue(token.getRawToken().length() > 20);
        verify(repository).save(token);
    }
}

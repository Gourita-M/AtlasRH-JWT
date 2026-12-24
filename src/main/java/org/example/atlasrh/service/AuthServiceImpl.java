package org.example.atlasrh.service;

import lombok.RequiredArgsConstructor;
import org.example.atlasrh.dto.AuthResponseDTO;
import org.example.atlasrh.model.Employee;
import org.example.atlasrh.repository.EmployeeRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import io.jsonwebtoken.JwtException;

@Service
@RequiredArgsConstructor
@Transactional
public class AuthServiceImpl implements AuthService{

    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;
    private final EmployeeRepository employeeRepository;
    private final RefreshTokenService refreshTokenService;

    @Override
    public AuthResponseDTO createTokens(UserDetails userDetails) {
        Employee employee = employeeRepository.findByEmail(userDetails.getUsername())
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        return refreshTokenService.createTokenPair(employee);
    }

    @Override
    public AuthResponseDTO refresh(String refreshToken) {
        return refreshTokenService.rotate(refreshToken);
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        try {
            String accessUsername = jwtService.extractUsername(accessToken);
            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(accessUsername);

            if (!jwtService.isTokenValid(accessToken, userDetails)) {
                throw invalidRefreshToken();
            }

            org.example.atlasrh.model.RefreshToken stored =
                    refreshTokenService.validate(refreshToken);
            if (!stored.getEmployee().getEmail().equals(accessUsername)) {
                throw invalidRefreshToken();
            }
            refreshTokenService.revoke(refreshToken);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            throw invalidRefreshToken();
        }
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED,
                "Invalid or expired refresh token"
        );
    }
}

package org.example.atlasrh.service;

import lombok.RequiredArgsConstructor;
import org.example.atlasrh.dto.AuthResponseDTO;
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

    @Override
    public AuthResponseDTO createTokens(UserDetails userDetails) {
        return new AuthResponseDTO(
                jwtService.generateAccessToken(userDetails),
                jwtService.generateRefreshToken(userDetails)
        );
    }

    @Override
    public AuthResponseDTO refresh(String refreshToken) {
        try {
            String username = jwtService.extractUsername(refreshToken);
            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(username);

            if (!jwtService.isRefreshTokenValid(refreshToken, userDetails)) {
                throw invalidRefreshToken();
            }

            return createTokens(userDetails);
        } catch (JwtException | IllegalArgumentException | UsernameNotFoundException ex) {
            throw invalidRefreshToken();
        }
    }

    @Override
    public void logout(String accessToken, String refreshToken) {
        try {
            String accessUsername = jwtService.extractUsername(accessToken);
            String refreshUsername = jwtService.extractUsername(refreshToken);

            if (!accessUsername.equals(refreshUsername)) {
                throw invalidRefreshToken();
            }

            UserDetails userDetails =
                    userDetailsService.loadUserByUsername(accessUsername);

            if (!jwtService.isTokenValid(accessToken, userDetails)
                    || !jwtService.isRefreshTokenValid(refreshToken, userDetails)) {
                throw invalidRefreshToken();
            }

            jwtService.revoke(accessToken);
            jwtService.revoke(refreshToken);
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

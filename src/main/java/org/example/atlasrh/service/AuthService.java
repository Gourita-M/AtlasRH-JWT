package org.example.atlasrh.service;

import org.springframework.web.server.ResponseStatusException;

public interface AuthService {
    UserResponseDTO register(RegisterRequestDTO request);
    AuthResponseDTO createTokens(UserDetails userDetails);
    AuthResponseDTO refresh(String refreshToken);
    void logout(String accessToken, String refreshToken);
    ResponseStatusException invalidRefreshToken();

}

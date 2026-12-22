package org.example.atlasrh.service;

import org.example.atlasrh.dto.AuthResponseDTO;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.server.ResponseStatusException;

public interface AuthService {
    AuthResponseDTO createTokens(UserDetails userDetails);
    AuthResponseDTO refresh(String refreshToken);
    void logout(String accessToken, String refreshToken);

}

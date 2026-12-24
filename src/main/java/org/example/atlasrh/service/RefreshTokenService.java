package org.example.atlasrh.service;

import org.example.atlasrh.dto.AuthResponseDTO;
import org.example.atlasrh.model.Employee;
import org.example.atlasrh.model.RefreshToken;

public interface RefreshTokenService {
    AuthResponseDTO createTokenPair(Employee employee);

    AuthResponseDTO rotate(String rawToken);

    void revoke(String rawToken);

    RefreshToken persist(Employee employee);

    RefreshToken validate(String rawToken);
}

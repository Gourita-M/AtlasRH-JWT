package org.example.atlasrh.dto;

public record AuthResponseDTO(
        String accessToken,
        String refreshToken
) {
}

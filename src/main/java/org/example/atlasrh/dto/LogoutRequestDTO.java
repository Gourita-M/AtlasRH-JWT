package org.example.atlasrh.dto;

import jakarta.validation.constraints.NotBlank;

public record LogoutRequestDTO(
        @NotBlank
        String refreshToken
) {
}

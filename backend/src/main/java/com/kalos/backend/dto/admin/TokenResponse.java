// TokenResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Paire de jetons : access JWT (15 min) et refresh opaque (expiration absolue de 8 h)")
public record TokenResponse(
    String tokenType,
    String accessToken,
    Instant accessTokenExpiresAt,
    String refreshToken,
    Instant refreshTokenExpiresAt
) {
    @Override
    public String toString() {
        return "TokenResponse[accessTokenExpiresAt=" + accessTokenExpiresAt + "]";
    }
}
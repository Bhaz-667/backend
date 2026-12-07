// LoginResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Résultat d'une tentative de connexion")
public record LoginResponse(
    @Schema(description = "AUTHENTICATED : tokens fournis. TOTP_REQUIRED : renvoyer la requête avec totpCode. "
        + "ENROLLMENT_REQUIRED : utiliser enrollmentToken sur /totp/enroll/begin et /totp/enroll/confirm.")
    Status status,
    TokenResponse tokens,
    String enrollmentToken,
    Instant enrollmentTokenExpiresAt
) {
    public enum Status { AUTHENTICATED, TOTP_REQUIRED, ENROLLMENT_REQUIRED }

    public static LoginResponse authenticated(TokenResponse tokens) {
        return new LoginResponse(Status.AUTHENTICATED, tokens, null, null);
    }

    public static LoginResponse totpRequired() {
        return new LoginResponse(Status.TOTP_REQUIRED, null, null, null);
    }

    public static LoginResponse enrollmentRequired(String token, Instant expiresAt) {
        return new LoginResponse(Status.ENROLLMENT_REQUIRED, null, token, expiresAt);
    }

    @Override
    public String toString() {
        return "LoginResponse[status=" + status + "]";
    }
}
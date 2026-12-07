// TotpEnrollmentResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Données d'enrôlement TOTP. Le secret n'est affiché qu'ici : à encoder en QR code côté front.")
public record TotpEnrollmentResponse(String secret, String otpAuthUri) {
    @Override
    public String toString() {
        return "TotpEnrollmentResponse[***]";
    }
}
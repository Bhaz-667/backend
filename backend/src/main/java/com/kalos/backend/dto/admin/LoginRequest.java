// LoginRequest.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(description = "Connexion au back-office. totpCode est omis lors d'une première étape (mot de passe seul).")
public record LoginRequest(
    @NotBlank @Email @Size(max = 180) String email,
    @NotBlank @Size(max = 128) String password,
    @Pattern(regexp = "\\d{6}", message = "Le code TOTP comporte 6 chiffres") String totpCode
) {
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]"; // jamais le mot de passe ni le code
    }
}
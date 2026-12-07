// CreateAdminRequest.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.AdminRole;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

@Schema(description = "Création d'un administrateur. Le mot de passe initial est transmis hors bande ; le TOTP sera enrôlé à la première connexion.")
public record CreateAdminRequest(
    @NotBlank @Email @Size(max = 180) String email,
    @NotBlank @Size(max = 120) String fullName,
    @NotBlank @Size(max = 128) String initialPassword,
    @NotEmpty Set<AdminRole> roles
) {
    @Override
    public String toString() {
        return "CreateAdminRequest[email=" + email + ", roles=" + roles + "]";
    }
}
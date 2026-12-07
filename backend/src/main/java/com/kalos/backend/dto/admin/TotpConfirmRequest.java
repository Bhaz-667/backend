// TotpConfirmRequest.java
package com.kalos.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record TotpConfirmRequest(
    @NotBlank @Pattern(regexp = "\\d{6}", message = "Le code TOTP comporte 6 chiffres") String code
) {
    @Override
    public String toString() {
        return "TotpConfirmRequest[***]";
    }
}
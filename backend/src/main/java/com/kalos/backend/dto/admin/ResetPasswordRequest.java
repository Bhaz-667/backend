// ResetPasswordRequest.java
package com.kalos.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
    @NotBlank @Size(max = 128) String newPassword,
    @NotBlank @Size(max = 500) String reason
) {
    @Override
    public String toString() {
        return "ResetPasswordRequest[***]";
    }
}
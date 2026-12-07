// UpdateConfigRequest.java
package com.kalos.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateConfigRequest(
    @NotBlank @Size(max = 30) String value,
    @NotBlank @Size(max = 500) String reason
) {
}
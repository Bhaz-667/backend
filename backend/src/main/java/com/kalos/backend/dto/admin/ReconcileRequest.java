// ReconcileRequest.java
package com.kalos.backend.dto.admin;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ReconcileRequest(@NotBlank @Size(max = 500) String reason) {
}
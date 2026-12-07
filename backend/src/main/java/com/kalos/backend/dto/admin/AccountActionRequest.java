// AccountActionRequest.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Motif obligatoire, conservé dans le journal d'audit")
public record AccountActionRequest(@NotBlank @Size(max = 500) String reason) {
}
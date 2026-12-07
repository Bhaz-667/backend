// ConfigParameterResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

public record ConfigParameterResponse(
    String key,
    @Schema(description = "null si le paramètre n'existe pas encore en base") String value,
    String type,
    BigDecimal min,
    BigDecimal max,
    String unit,
    String description,
    Instant updatedAt
) {
}
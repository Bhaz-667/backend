// LiquidityView.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.LiquidityStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Liquidité d'UNE devise. Les devises ne sont jamais additionnées entre elles.")
public record LiquidityView(
    String currency,
    LiquidityStatus status,
    boolean criticalAlert,
    @Schema(description = "null si le fournisseur est indisponible") BigDecimal balance,
    BigDecimal commitments,
    BigDecimal safetyThreshold,
    BigDecimal shortfall,
    BigDecimal headroom
) {
}
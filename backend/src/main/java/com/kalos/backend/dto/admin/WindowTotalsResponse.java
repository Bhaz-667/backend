// WindowTotalsResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(description = "Totaux d'une fenêtre, par devise. Les transactions COMPLETED uniquement : les remboursements sont exclus.")
public record WindowTotalsResponse(
    String window,
    BigDecimal totalCollectedXof,
    BigDecimal totalPaidOutXof,
    BigDecimal totalCollectedUsdt,
    BigDecimal totalPaidOutUsdt,
    BigDecimal commissionXof,
    BigDecimal commissionUsdt
) {
}
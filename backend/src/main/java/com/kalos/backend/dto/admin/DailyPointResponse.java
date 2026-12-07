// DailyPointResponse.java
package com.kalos.backend.dto.admin;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyPointResponse(LocalDate day, BigDecimal collectedXof, BigDecimal paidOutXof,
                                 BigDecimal collectedUsdt, BigDecimal paidOutUsdt,
                                 BigDecimal commissionXof, BigDecimal commissionUsdt) {
}
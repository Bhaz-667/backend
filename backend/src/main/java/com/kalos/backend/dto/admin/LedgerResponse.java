// LedgerResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.List;

public record LedgerResponse(
    List<LedgerEntryResponse> entries,
    @Schema(description = "Devise de la créance REFUND_PAYABLE encore ouverte, ou null") String openRefundPayableCurrency,
    @Schema(description = "Montant de la créance REFUND_PAYABLE encore ouverte, ou null") BigDecimal openRefundPayableAmount
) {
}
// AdminTransactionSummaryResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.RefundState;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;

@Schema(description = "Vue liste : numéros toujours masqués")
public record AdminTransactionSummaryResponse(
    String reference,
    TransactionDirection direction,
    TransactionStatus status,
    String networkCode,
    String operator,
    BigDecimal amountFcfa,
    BigDecimal amountUsdt,
    @Schema(example = "+228 90 ** ** 56") String maskedPhone,
    @Schema(description = "Condition dérivée (non un statut) : cas ambigu ou bloqué à traiter") boolean manualReview,
    RefundState refundState,
    boolean refundExecuted,
    Instant refundExecutedAt,
    Instant createdAt,
    Instant updatedAt
) {
}
// DashboardSummaryResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.TransactionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DashboardSummaryResponse(
    Instant asOf,
    List<WindowTotalsResponse> windows,
    Map<TransactionStatus, Long> countsByStatus,
    @Schema(description = "Condition dérivée (non un statut) : cas ambigus ou versements bloqués") long manualReviewCount,
    @Schema(description = "REFUNDED avec refund_executed_at nul : remboursements encore à exécuter") long pendingRefundCount,
    HealthView health
) {
}
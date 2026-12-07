// AdminTransactionDetailResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.RefundState;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record AdminTransactionDetailResponse(
    String reference,
    TransactionDirection direction,
    TransactionStatus status,
    String networkCode,
    String operator,
    BigDecimal amountFcfa,
    BigDecimal amountUsdt,
    @Schema(description = "Numéro complet pour SUPER_ADMIN/FINANCE_OPERATOR, masqué sinon") String phone,
    @Schema(description = "Adresse de réception (Flux 2) : complète pour SUPER_ADMIN/FINANCE_OPERATOR, absente sinon") String receptionAddress,
    String depositAddress,
    String onChainTxHash,
    String payoutProviderReference,
    boolean payoutAttemptMarkerSet,
    Instant cryptoPayoutAttemptedAt,
    Instant payoutRequestedAt,
    String failureReason,
    boolean manualReview,
    RefundState refundState,
    boolean refundExecuted,
    Instant refundExecutedAt,
    String refundProofReference,
    UUID refundExecutedBy,
    @Schema(description = "Actions possibles dans l'état courant ET pour le rôle de l'appelant : FORCE_COMPLETE, FORCE_REFUND, MARK_REFUND_EXECUTED, RECONCILE, ADD_NOTE")
    Set<String> availableActions,
    Instant createdAt,
    Instant updatedAt
) {
}
package com.kalos.backend.dto.response;

import com.kalos.backend.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Réponse de suivi ("polling") de l'avancement d'une transaction par sa référence.
 * Utilisée par le mobile pour rafraîchir l'écran de suivi jusqu'à COMPLETED/FAILED/EXPIRED.
 */
public record TransactionStatusResponse(
        String reference,
        TransactionStatus status,
        BigDecimal amountFcfa,
        BigDecimal amountUsdt,
        String depositAddress,
        String onChainTxHash,
        Integer currentConfirmations,
        Integer requiredConfirmations,
        Instant expiresAt,
        Instant completedAt,
        String failureReason,
        Instant createdAt
) {
}
package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

/** Suivi public. Aucun motif d'échec brut du fournisseur : seulement un message générique par statut. */
public record MobileMoneyToCryptoStatusResponse(
        String reference,
        TransactionStatus status,
        String message,
        BigDecimal amountFcfa,
        CryptoNetworkCode cryptoNetworkCode,
        BigDecimal netUsdt,
        String receptionAddress,
        String onChainTxHash,
        String explorerUrl,
        Instant expiresAt,
        Instant completedAt,
        Instant createdAt
) {
}
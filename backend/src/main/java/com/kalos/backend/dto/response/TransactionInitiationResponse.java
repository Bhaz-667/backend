package com.kalos.backend.dto.response;

import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Réponse retournée juste après l'initiation d'une transaction : c'est l'écran
 * "Validation" du cahier des charges (estimation figée + adresse de dépôt).
 */
public record TransactionInitiationResponse(
        String reference,
        TransactionStatus status,
        BigDecimal amountFcfa,
        BigDecimal amountUsdt,
        BigDecimal exchangeRateApplied,
        CryptoNetworkResponse cryptoNetwork,
        String depositAddress,
        Integer requiredConfirmations,
        String destinationPhoneNumber,
        MobileMoneyOperator mobileMoneyOperator,
        Instant expiresAt,
        Instant createdAt
) {
}
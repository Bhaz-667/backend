package com.kalos.backend.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Taux de change actuellement en vigueur, exposé publiquement (ex: pour affichage
 * "1 USDT ≈ 610 FCFA" en page d'accueil).
 */
public record ExchangeRateResponse(
        String baseCurrency,
        String quoteCurrency,
        BigDecimal rate,
        Instant effectiveFrom
) {
}
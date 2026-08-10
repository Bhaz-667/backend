package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/**
 * Résultat de la simulation : ce que l'utilisateur verra avant de valider (montant USDT
 * à déposer, taux appliqué, frais réseau estimés, commission). Purement indicatif :
 * les valeurs réelles ne sont figées qu'à l'initiation.
 */
public record TransactionQuoteResponse(
        BigDecimal amountFcfa,
        CryptoNetworkCode cryptoNetworkCode,
        BigDecimal exchangeRateApplied,
        BigDecimal amountUsdt,
        BigDecimal estimatedNetworkFee,
        BigDecimal commissionFcfa,
        BigDecimal netPayoutFcfa
) {
}
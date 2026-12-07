package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/**
 * Devis indicatif : le taux est figé à l'initiation, jamais ici.
 * grossUsdt = netUsdt + commissionUsdt + networkFeeUsdt.
 */
public record MobileMoneyToCryptoQuoteResponse(
        BigDecimal amountFcfa,
        CryptoNetworkCode cryptoNetworkCode,
        BigDecimal exchangeRateApplied,
        BigDecimal grossUsdt,
        BigDecimal commissionUsdt,
        BigDecimal commissionFcfa,
        /** Frais réseau effectivement déduits (0 si KALOS les supporte). */
        BigDecimal networkFeeUsdt,
        BigDecimal netUsdt
) {
}
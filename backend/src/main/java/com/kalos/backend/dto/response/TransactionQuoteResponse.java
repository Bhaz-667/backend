package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/**
 * Résultat de la simulation. Commission réintroduite (V5, 1%) : netPayoutFcfa = amountFcfa -
 * commissionFcfa. L'équivalent USDT de la commission (commissionUsdt) reste un détail de
 * comptabilité interne, non exposé ici.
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
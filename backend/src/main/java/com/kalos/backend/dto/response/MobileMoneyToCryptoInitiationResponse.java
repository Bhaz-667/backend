package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record MobileMoneyToCryptoInitiationResponse(
        String reference,
        TransactionStatus status,
        BigDecimal amountFcfa,
        CryptoNetworkCode cryptoNetworkCode,
        BigDecimal exchangeRateApplied,
        BigDecimal grossUsdt,
        BigDecimal commissionUsdt,
        BigDecimal networkFeeUsdt,
        BigDecimal netUsdt,
        String receptionAddress,
        MobileMoneyOperator payerOperator,
        Instant expiresAt,
        Instant createdAt
) {
}
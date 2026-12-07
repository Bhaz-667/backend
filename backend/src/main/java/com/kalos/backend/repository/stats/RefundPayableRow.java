package com.kalos.backend.repository.stats;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/** Créance REFUND_PAYABLE nette (crédits - débits) pour un réseau et une devise. */
public record RefundPayableRow(CryptoNetworkCode network, String currency, BigDecimal net) {
}
package com.kalos.backend.repository.stats;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/** network peut être null (transaction sans réseau). */
public record CommitmentRow(CryptoNetworkCode network, BigDecimal amount) {
}
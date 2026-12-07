package com.kalos.backend.service.admin;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;

import java.time.Instant;

/** Tous les filtres sont optionnels et combinables ; les correspondances sont exactes (pas de recherche partielle sur les données personnelles). */
public record TransactionSearchFilter(
    String reference, TransactionDirection direction, TransactionStatus status,
    CryptoNetworkCode cryptoNetworkCode, MobileMoneyOperator operator, Instant from, Instant to,
    String phone, String txHash, String providerReference
) {
}
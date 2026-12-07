package com.kalos.backend.service;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;

public interface TransactionService {

    TransactionQuoteResponse computeQuote(TransactionQuoteRequest request);

    TransactionInitiationResponse initiateTransaction(
            InitiateTransactionRequest request,
            String originIpAddress,
            String userAgent
    );

    TransactionStatusResponse getStatusByReference(String reference);

    /**
     * Fait passer en EXPIRED toute transaction AWAITING_DEPOSIT dont la date limite de dépôt
     * est dépassée. Appelé par le job planifié (Étape 8). Retourne le nombre de transactions expirées.
     */
    int expireStaleAwaitingDepositTransactions();
}
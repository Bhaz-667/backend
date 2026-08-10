package com.kalos.backend.service;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;

public interface TransactionService {

    /** Simulation en temps réel (étape "Saisie" du flux Send Money) — aucune persistance. */
    TransactionQuoteResponse computeQuote(TransactionQuoteRequest request);

    /** Crée la transaction, attribue l'adresse de dépôt et fige le taux (étape "Validation"). */
    TransactionInitiationResponse initiateTransaction(
            InitiateTransactionRequest request,
            String originIpAddress,
            String userAgent
    );

    /** Consultation de l'avancement par référence, pour le polling côté mobile. */
    TransactionStatusResponse getStatusByReference(String reference);
}
package com.kalos.backend.service;

import com.kalos.backend.entity.PaymentWebhookLog;

import java.util.Optional;

public interface TransactionWebhookProcessingService {

    /**
     * Traite un IPN de dépôt CoinPayments. Retourne la référence de la transaction dont le
     * versement doit être exécuté (APRÈS commit, par PayoutExecutionService), ou vide.
     */
    Optional<String> processCoinPaymentsIpn(String rawBody, PaymentWebhookLog logEntry);

    /** Le callback PayDunya n'est qu'un déclencheur : le statut réel est relu via check-status. */
    void processPayDunyaCallback(String rawBody, PaymentWebhookLog logEntry);

    /** Rattrapage d'une transaction en PAYMENT_PROCESSING (appelé par le job de réconciliation). */
    void reconcilePaymentProcessing(String transactionReference);
}
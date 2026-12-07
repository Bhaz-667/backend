package com.kalos.backend.service;

import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.WebhookSource;

import java.util.UUID;

public interface WebhookLogService {

    /**
     * Enregistre immédiatement et intégralement la notification brute reçue, avant toute
     * interprétation métier. Statut initial déduit du résultat de vérification de signature
     * (RECEIVED si valide, SIGNATURE_INVALID sinon).
     */
    PaymentWebhookLog recordIncomingWebhook(
            WebhookSource source,
            String eventType,
            String rawPayload,
            String httpHeadersJson,
            String originIpAddress,
            boolean signatureValid
    );

    void attachTransaction(UUID logId, Transaction transaction);

    void markProcessed(UUID logId);

    void markIgnoredDuplicate(UUID logId);

    void markProcessingFailed(UUID logId, String errorMessage);
}
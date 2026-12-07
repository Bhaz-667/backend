package com.kalos.backend.service;

import com.kalos.backend.entity.Transaction;

public interface IdempotenceService {

    String hashPayload(String requestPayload);

    IdempotencyCheckResult checkAndLock(String keyValue, String requestHash);

    void markCompleted(String keyValue, int responseStatusCode, String responseBody, Transaction transaction);

    void markFailed(String keyValue);

    /** Supprime toutes les clés d'idempotence expirées. Appelé par le job planifié (Étape 8). Retourne le nombre supprimé. */
    int purgeExpiredKeys();
}
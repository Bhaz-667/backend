package com.kalos.backend.service;

import com.kalos.backend.entity.Transaction;

public interface IdempotenceService {

    /** Empreinte SHA-256 hexadécimale du corps de requête, utilisée pour détecter les conflits de clé. */
    String hashPayload(String requestPayload);

    /**
     * Vérifie l'état de la clé et, si elle est libre ou expirée, verrouille immédiatement
     * un nouvel enregistrement en statut IN_PROGRESS (transaction courte, voir l'implémentation).
     */
    IdempotencyCheckResult checkAndLock(String keyValue, String requestHash);

    /** Marque la clé comme terminée avec succès et enregistre la réponse à rejouer en cas de duplicata. */
    void markCompleted(String keyValue, int responseStatusCode, String responseBody, Transaction transaction);

    /** Marque la clé comme échouée : une nouvelle tentative avec la même clé sera alors acceptée. */
    void markFailed(String keyValue);
}
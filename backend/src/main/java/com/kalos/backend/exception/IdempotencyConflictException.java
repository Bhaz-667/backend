package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Remplace la construction manuelle d'ApiErrorResponse jusqu'ici codée en dur dans
 * TransactionController (Étape 5). Deux causes distinctes, portées par un errorCode différent,
 * pour permettre au client mobile de réagir différemment (ré-essayer plus tard vs. bug d'intégration).
 */
public class IdempotencyConflictException extends KalosBusinessException {

    private IdempotencyConflictException(String errorCode, String message) {
        super(errorCode, message, HttpStatus.CONFLICT);
    }

    public static IdempotencyConflictException concurrentRequestInProgress() {
        return new IdempotencyConflictException(
                "IDEMPOTENCY_CONCURRENT_REQUEST",
                "Une requête avec cette clé d'idempotence est déjà en cours de traitement. Réessayez dans quelques instants."
        );
    }

    public static IdempotencyConflictException payloadConflict() {
        return new IdempotencyConflictException(
                "IDEMPOTENCY_PAYLOAD_CONFLICT",
                "Cette clé Idempotency-Key a déjà été utilisée avec un contenu de requête différent."
        );
    }
}
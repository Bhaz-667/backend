package com.kalos.backend.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Format standard et unique de toute réponse d'erreur de l'API KALOS.
 * Utilisé par le handler d'exceptions global (voir package `exception`, Étape 9).
 * Défini dès maintenant pour que les DTOs de réponse et les contrôleurs (Étape 5)
 * s'appuient sur un contrat d'erreur stable.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldError> fieldErrors
) {
    /**
     * Détail d'une erreur de validation Jakarta portant sur un champ précis.
     */
    public record FieldError(
            String field,
            String rejectedValue,
            String message
    ) {
    }
}
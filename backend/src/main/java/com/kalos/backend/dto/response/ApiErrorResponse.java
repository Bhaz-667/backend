package com.kalos.backend.dto.response;

import java.time.Instant;
import java.util.List;

/**
 * Format standard et unique de toute réponse d'erreur de l'API KALOS.
 * errorCode est un identifiant technique STABLE (contrairement à message, qui peut évoluer
 * ou être traduit) : c'est lui que le client mobile doit utiliser pour un branchement logique
 * (ex: afficher un écran dédié sur BLACKLISTED_ENTITY), jamais le texte de message.
 */
public record ApiErrorResponse(
        Instant timestamp,
        int status,
        String error,
        String errorCode,
        String message,
        String path,
        List<FieldError> fieldErrors
) {
    public record FieldError(
            String field,
            String rejectedValue,
            String message
    ) {
    }
}
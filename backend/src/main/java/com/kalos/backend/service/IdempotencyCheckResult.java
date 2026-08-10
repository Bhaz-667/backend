package com.kalos.backend.service;

/**
 * Résultat de la vérification d'idempotence, modélisé en type scellé pour forcer
 * l'appelant (controller, Étape 5) à gérer explicitement chaque cas — aucune branche
 * ne peut être oubliée silencieusement.
 */
public sealed interface IdempotencyCheckResult {

    /** Aucune requête antérieure valide : le traitement métier peut démarrer. */
    record Proceed(String keyValue) implements IdempotencyCheckResult {
    }

    /** Requête déjà traitée avec succès et même payload : on rejoue la réponse stockée telle quelle. */
    record Replay(int statusCode, String responseBody) implements IdempotencyCheckResult {
    }

    /** Même clé, requête concurrente encore en cours de traitement : à rejeter (409). */
    record ConcurrentRequestInProgress() implements IdempotencyCheckResult {
    }

    /** Même clé réutilisée avec un payload différent : erreur d'intégration côté client (409). */
    record PayloadConflict() implements IdempotencyCheckResult {
    }
}
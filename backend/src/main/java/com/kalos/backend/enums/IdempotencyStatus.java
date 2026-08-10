package com.kalos.backend.enums;

/**
 * Statut du traitement associé à une clé d'idempotence.
 */
public enum IdempotencyStatus {
    /** La requête est en cours de traitement : toute requête concurrente avec la même clé doit être rejetée/bloquée. */
    IN_PROGRESS,

    /** Le traitement est terminé avec succès : la réponse stockée peut être rejouée telle quelle. */
    COMPLETED,

    /** Le traitement a échoué : la clé peut être libérée pour une nouvelle tentative selon la politique métier. */
    FAILED
}
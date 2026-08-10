package com.kalos.backend.enums;

/**
 * Niveau de sévérité d'un blocage anti-fraude, utilisé pour moduler la réponse
 * (blocage strict vs vérification manuelle renforcée).
 */
public enum BlacklistSeverity {
    LOW,
    MEDIUM,
    HIGH,
    CRITICAL
}
package com.kalos.backend.enums;

/**
 * Statut de traitement d'un webhook reçu, à des fins d'audit et de rejeu (replay).
 */
public enum WebhookStatus {
    RECEIVED,
    SIGNATURE_INVALID,
    PROCESSED,
    IGNORED_DUPLICATE,
    PROCESSING_FAILED
}
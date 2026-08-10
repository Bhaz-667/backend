package com.kalos.backend.enums;

/**
 * Origine d'un événement webhook reçu par le système (pour PaymentWebhookLog).
 */
public enum WebhookSource {
    TATUM,
    BITQUERY,
    FEDAPAY,
    CINETPAY,
    INTERNAL
}
package com.kalos.backend.enums;

/**
 * Origine d'un événement webhook reçu par le système (pour PaymentWebhookLog).
 * Mise à jour : CoinPayments (crypto) et PayDunya (Mobile Money) remplacent
 * respectivement Tatum/Bitquery et FedaPay/CinetPay.
 */
public enum WebhookSource {
    COINPAYMENTS,
    PAYDUNYA,
    INTERNAL
}
package com.kalos.backend.util;

public final class SystemConfigKeys {

    private SystemConfigKeys() {
    }

    public static final String TRANSACTION_MIN_AMOUNT_FCFA = "TRANSACTION_MIN_AMOUNT_FCFA";
    public static final String TRANSACTION_MAX_AMOUNT_FCFA = "TRANSACTION_MAX_AMOUNT_FCFA";
    public static final String DEPOSIT_TIMEOUT_MINUTES = "DEPOSIT_TIMEOUT_MINUTES";
    public static final String IDEMPOTENCY_KEY_TTL_HOURS = "IDEMPOTENCY_KEY_TTL_HOURS";

    public static final String PAYMENT_PROCESSING_RECONCILIATION_THRESHOLD_MINUTES =
            "PAYMENT_PROCESSING_RECONCILIATION_THRESHOLD_MINUTES";
    public static final String PAYMENT_PROCESSING_HARD_FAILURE_THRESHOLD_MINUTES =
            "PAYMENT_PROCESSING_HARD_FAILURE_THRESHOLD_MINUTES";

    public static final String COMMISSION_RATE_PERCENT = "COMMISSION_RATE_PERCENT";

    public static final String DEPOSIT_UNDERPAYMENT_TOLERANCE_USDT = "DEPOSIT_UNDERPAYMENT_TOLERANCE_USDT";

    /** Phase C : âge maximal (jours) du taux de change actif. Lue via SystemConfigService.getInt(...). */
    public static final String EXCHANGE_RATE_MAX_AGE_DAYS = "EXCHANGE_RATE_MAX_AGE_DAYS";

    /** Phase E : Durée (minutes) laissée pour valider le paiement Mobile Money du Flux 2. */
    public static final String MM_PAYMENT_TIMEOUT_MINUTES = "MM_PAYMENT_TIMEOUT_MINUTES";

    /** Phase E : Déduction ou non des frais réseau de la blockchain sur le net utilisateur (Flux 2). */
    public static final String MM_TO_CRYPTO_DEDUCT_NETWORK_FEE = "MM_TO_CRYPTO_DEDUCT_NETWORK_FEE";
}
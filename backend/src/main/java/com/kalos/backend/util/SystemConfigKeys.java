package com.kalos.backend.util;

/**
 * Clés de configuration dynamique, alignées sur les données de référence
 * insérées dans V1__init_schema.sql. Centralisées ici pour éviter les chaînes
 * magiques dispersées dans les services.
 */
public final class SystemConfigKeys {

    private SystemConfigKeys() {
    }

    public static final String TRANSACTION_MIN_AMOUNT_FCFA = "TRANSACTION_MIN_AMOUNT_FCFA";
    public static final String TRANSACTION_MAX_AMOUNT_FCFA = "TRANSACTION_MAX_AMOUNT_FCFA";
    public static final String DEPOSIT_TIMEOUT_MINUTES = "DEPOSIT_TIMEOUT_MINUTES";
    public static final String COMMISSION_RATE_PERCENT = "COMMISSION_RATE_PERCENT";
    public static final String IDEMPOTENCY_KEY_TTL_HOURS = "IDEMPOTENCY_KEY_TTL_HOURS";
}
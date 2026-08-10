package com.kalos.backend.service;

import java.math.BigDecimal;

public interface SystemConfigService {

    // --- Accès génériques typés ---

    String getString(String key);

    String getString(String key, String defaultValue);

    int getInt(String key);

    int getInt(String key, int defaultValue);

    BigDecimal getDecimal(String key);

    BigDecimal getDecimal(String key, BigDecimal defaultValue);

    boolean getBoolean(String key);

    boolean getBoolean(String key, boolean defaultValue);

    // --- Raccourcis métier, alignés sur les données de référence V1__init_schema.sql ---

    BigDecimal getMinTransactionAmountFcfa();

    BigDecimal getMaxTransactionAmountFcfa();

    int getDepositTimeoutMinutes();

    BigDecimal getCommissionRatePercent();

    int getIdempotencyKeyTtlHours();
}
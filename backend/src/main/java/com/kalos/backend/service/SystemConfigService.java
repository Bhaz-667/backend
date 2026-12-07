package com.kalos.backend.service;

import com.kalos.backend.entity.SystemConfigEntry;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

public interface SystemConfigService {

    String getString(String key);

    String getString(String key, String defaultValue);

    int getInt(String key);

    int getInt(String key, int defaultValue);

    BigDecimal getDecimal(String key);

    BigDecimal getDecimal(String key, BigDecimal defaultValue);

    boolean getBoolean(String key);

    boolean getBoolean(String key, boolean defaultValue);

    BigDecimal getMinTransactionAmountFcfa();

    BigDecimal getMaxTransactionAmountFcfa();

    int getDepositTimeoutMinutes();

    int getIdempotencyKeyTtlHours();

    int getPaymentProcessingReconciliationThresholdMinutes();

    int getPaymentProcessingHardFailureThresholdMinutes();

    /** Tolérance (USDT) entre montant attendu et montant reçu. */
    BigDecimal getDepositUnderpaymentToleranceUsdt();

    /** Taux de commission KALOS (%), appliqué dans les deux sens de transaction (V5). */
    BigDecimal getCommissionRatePercent();

    /** Phase E : Délai d'expiration (minutes) pour le paiement Mobile Money du Flux 2. */
    int getMobileMoneyPaymentTimeoutMinutes();

    /** Phase E : Indique si les frais réseau de la blockchain sont déduits du montant net utilisateur (Flux 2). */
    boolean isFlow2NetworkFeeDeducted();

    /** Lecture brute des clés demandées (clés absentes en base : omises). Sans verrou. */
    List<SystemConfigEntry> findEntries(Collection<String> keys);

    /** Verrouille les lignes demandées (FOR UPDATE, ordre de clé stable) : exige une transaction. */
    List<SystemConfigEntry> lockEntries(Collection<String> keys);

    /** Écrit la valeur dans la transaction de l'appelant et invalide tout cache de lecture. La clé doit exister. */
    SystemConfigEntry applyValue(String key, String newValue);
}
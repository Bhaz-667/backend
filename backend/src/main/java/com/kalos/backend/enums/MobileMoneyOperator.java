package com.kalos.backend.enums;

/**
 * Opérateurs Mobile Money supportés. TMONEY et MOOV_MONEY ont été renommés en MIXX_BY_YAS
 * et MOOV_AFRICA pour refléter le rebranding des opérateurs togolais (Togocom -> Yas ->
 * Mixx by Yas). Détecté automatiquement à partir du préfixe du numéro de téléphone du
 * bénéficiaire (voir MobileMoneyOperatorDetector), l'utilisateur ne le choisit plus.
 */
public enum MobileMoneyOperator {
    MIXX_BY_YAS,
    MOOV_AFRICA,
    MTN_MOMO,
    ORANGE_MONEY,
    WAVE
}
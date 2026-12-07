package com.kalos.backend.enums;

/**
 * Sens d'une transaction KALOS. CRYPTO_TO_MOBILE_MONEY est le seul sens implémenté à ce
 * stade (Flux 1, opérationnel) ; MOBILE_MONEY_TO_CRYPTO sera activé en Phase E (Flux 2).
 * Introduit dès la Phase B pour que le champ existe en base et sur l'entité avant que la
 * logique métier du second sens ne soit écrite — évite une migration de schéma supplémentaire.
 */
public enum TransactionDirection {
    CRYPTO_TO_MOBILE_MONEY,
    MOBILE_MONEY_TO_CRYPTO
}
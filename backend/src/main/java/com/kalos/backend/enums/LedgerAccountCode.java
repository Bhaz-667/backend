package com.kalos.backend.enums;

/**
 * Comptes internes utilisés dans le grand livre KALOS.
 * Permet de tracer précisément où va chaque mouvement de fonds.
 */
public enum LedgerAccountCode {
    /** Compte de détention des USDT reçus des utilisateurs (wallet de collecte). */
    USDT_HOLDING,

    /** Compte de sortie représentant les versements Mobile Money effectués. */
    FCFA_PAYOUT,

    /** Compte de revenu : commission KALOS prélevée sur chaque transaction. */
    COMMISSION_REVENUE,

    /** Compte de frais réseau blockchain supportés par KALOS. */
    NETWORK_FEE_EXPENSE,

    /** Compte de remboursement en cas d'échec après dépôt confirmé. */
    REFUND_PAYABLE
}
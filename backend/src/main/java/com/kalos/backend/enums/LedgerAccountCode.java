package com.kalos.backend.enums;

/** Comptes internes du grand livre KALOS. */
public enum LedgerAccountCode {
    /** Compte de détention des USDT (dépôts reçus, retraits envoyés). */
    USDT_HOLDING,

    /** Versements Mobile Money effectués (Flux 1). */
    FCFA_PAYOUT,

    /** FCFA encaissés via Mobile Money (Flux 2). */
    FCFA_COLLECTION,

    /** Commission KALOS (1 %, bidirectionnelle). */
    COMMISSION_REVENUE,

    /** Frais réseau blockchain supportés par KALOS. */
    NETWORK_FEE_EXPENSE,

    /** Créance de remboursement envers l'utilisateur (USDT pour le Flux 1, XOF pour le Flux 2). */
    REFUND_PAYABLE
}
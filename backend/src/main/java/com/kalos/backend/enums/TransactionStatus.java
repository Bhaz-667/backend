package com.kalos.backend.enums;

/**
 * Machine à états de la transaction KALOS.
 * Flux nominal :
 * PENDING -> AWAITING_DEPOSIT -> DEPOSIT_DETECTED -> DEPOSIT_CONFIRMED
 *          -> PAYMENT_PROCESSING -> COMPLETED
 *
 * Flux d'échec possibles à chaque étape : FAILED, EXPIRED, CANCELLED, REFUNDED.
 */
public enum TransactionStatus {

    /** Transaction créée, en attente de génération de l'adresse de dépôt. */
    PENDING,

    /** Adresse de dépôt générée et communiquée à l'utilisateur, en attente du dépôt on-chain. */
    AWAITING_DEPOSIT,

    /** Une transaction on-chain a été détectée sur l'adresse de dépôt (mempool ou 1ère confirmation). */
    DEPOSIT_DETECTED,

    /** Le nombre de confirmations requis par le réseau a été atteint. */
    DEPOSIT_CONFIRMED,

    /** Le paiement Mobile Money a été déclenché auprès de l'agrégateur (FedaPay/CinetPay). */
    PAYMENT_PROCESSING,

    /** Le paiement Mobile Money a été confirmé reçu par le bénéficiaire. Etat terminal (succès). */
    COMPLETED,

    /** Echec technique ou métier à n'importe quelle étape. Etat terminal. */
    FAILED,

    /** L'utilisateur n'a pas déposé les fonds dans le délai imparti. Etat terminal. */
    EXPIRED,

    /** Annulée manuellement (support/admin) avant dépôt on-chain. Etat terminal. */
    CANCELLED,

    /** Dépôt reçu mais paiement Mobile Money impossible : remboursement crypto initié. Etat terminal. */
    REFUNDED
}
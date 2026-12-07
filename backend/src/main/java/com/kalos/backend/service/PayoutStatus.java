package com.kalos.backend.service;

/** Statut d'un versement Mobile Money, normalisé indépendamment du fournisseur. */
public enum PayoutStatus {
    /** Versement confirmé comme reçu. */
    SUCCEEDED,
    /** Versement définitivement échoué : rien n'a été (ou ne sera) envoyé. */
    FAILED,
    /** Ordre créé mais pas encore soumis à l'opérateur : il faut soumettre à nouveau avec le même jeton. */
    CREATED,
    /** Soumis, en attente du résultat de l'opérateur. */
    PENDING,
    /** Statut inconnu ou fournisseur injoignable. */
    UNKNOWN
}
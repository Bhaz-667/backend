package com.kalos.backend.enums;

/**
 * Agrégateur de paiement local utilisé pour déclencher le versement Mobile Money.
 * Conservé en enum (plutôt qu'une constante unique) pour permettre l'ajout futur
 * d'un second agrégateur sans migration de schéma supplémentaire.
 */
public enum PayoutAggregator {
    PAYDUNYA,
    COINPAYMENTS
}
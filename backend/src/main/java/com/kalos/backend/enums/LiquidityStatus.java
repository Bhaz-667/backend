package com.kalos.backend.enums;

/** Résultat de la comparaison solde fournisseur / engagements ouverts, pour UNE devise à la fois. */
public enum LiquidityStatus {
    /** Solde suffisant et au-dessus du seuil de sécurité. */
    OK,
    /** Solde couvrant les engagements mais inférieur au seuil de sécurité configuré. Alerte critique. */
    BELOW_SAFETY_THRESHOLD,
    /** Solde inférieur aux engagements ouverts. Alerte critique. */
    INSUFFICIENT,
    /** Fournisseur indisponible : la liquidité ne peut pas être évaluée (ce n'est ni un succès ni un solde nul). */
    UNKNOWN
}
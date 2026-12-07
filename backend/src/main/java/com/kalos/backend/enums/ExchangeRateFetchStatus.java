package com.kalos.backend.enums;

/** Résultat d'une tentative de synchronisation du taux de change. */
public enum ExchangeRateFetchStatus {
    /** Nouveau taux récupéré et activé (l'ancien est historisé). */
    SUCCESS,
    /** Taux récupéré mais identique au taux actif (même date de publication, même valeur) : rien à insérer. */
    UNCHANGED,
    /** Appel impossible ou réponse invalide : le taux actif reste inchangé. */
    FAILURE
}
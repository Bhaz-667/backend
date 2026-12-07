package com.kalos.backend.service;

import com.kalos.backend.enums.MobileMoneyOperator;

/** Port d'encaissement Mobile Money (implémenté par l'adaptateur PayDunya Collect). */
public interface MobileMoneyCollectionService {

    /** Crée la facture de collecte. Aucun débit à ce stade. Lève ExternalProviderException en cas d'échec. */
    String createCollection(String transactionReference, long amountFcfa, String description);

    /**
     * Pousse la demande de paiement sur le téléphone du payeur.
     * @return false si l'opérateur a refusé SANS ambiguïté ; lève ExternalProviderException si le résultat est ambigu.
     */
    boolean requestPayment(String transactionReference, String collectionToken, String payerPhoneNumber, MobileMoneyOperator operator);

    /** Relecture authentifiée du statut. Ne lève jamais : un fournisseur injoignable donne UNKNOWN. */
    CollectionStatusResult queryCollection(String collectionToken);
}
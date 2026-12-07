package com.kalos.backend.service;

import com.kalos.backend.enums.MobileMoneyOperator;

/**
 * Port vers le fournisseur de versement Mobile Money, en deux temps pour pouvoir enregistrer
 * le jeton de l'ordre AVANT que les fonds puissent partir.
 */
public interface MobileMoneyPayoutService {

    /**
     * Crée l'ordre de versement et retourne son jeton. Aucun fonds ne part à cette étape :
     * l'appel peut être rejoué sans risque. Lève ExternalProviderException en cas d'échec.
     */
    String createPayoutOrder(String transactionReference, long amountFcfa, String phoneNumber, MobileMoneyOperator operator);

    /**
     * Soumet l'ordre à l'opérateur (les fonds partent). Toute exception est AMBIGUË :
     * l'état réel doit être relevé via MobileMoneyPayoutStatusService.
     */
    void submitPayoutOrder(String transactionReference, String payoutToken);
}
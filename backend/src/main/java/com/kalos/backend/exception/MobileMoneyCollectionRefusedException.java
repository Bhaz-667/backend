package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

/** L'opérateur a refusé d'initier le paiement. Le motif du fournisseur n'est jamais exposé. */
public class MobileMoneyCollectionRefusedException extends KalosBusinessException {

    public MobileMoneyCollectionRefusedException() {
        super("MOBILE_MONEY_COLLECTION_REFUSED",
                "Le paiement n'a pas pu être initié auprès de votre opérateur. Vérifiez votre numéro et votre solde, puis réessayez.",
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
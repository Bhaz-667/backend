package com.kalos.backend.service;

import java.math.BigDecimal;

/** amountFcfa et customReference servent à recouper la facture avec la transaction avant tout envoi de crypto. */
public record CollectionStatusResult(CollectionStatus status, BigDecimal amountFcfa, String customReference) {

    public static CollectionStatusResult unknown() {
        return new CollectionStatusResult(CollectionStatus.UNKNOWN, null, null);
    }
}
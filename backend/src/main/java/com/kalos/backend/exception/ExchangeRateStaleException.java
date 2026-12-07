package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class ExchangeRateStaleException extends KalosBusinessException {

    public ExchangeRateStaleException(String baseCurrency, String quoteCurrency, long ageDays, int maxAgeDays) {
        super("EXCHANGE_RATE_STALE",
                String.format("Le taux de change %s/%s n'est plus à jour (%d jours, maximum autorisé : %d). "
                        + "Les nouveaux devis sont temporairement suspendus.", baseCurrency, quoteCurrency, ageDays, maxAgeDays),
                HttpStatus.SERVICE_UNAVAILABLE);
    }
}
package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class ExchangeRateUnavailableException extends KalosBusinessException {

    public ExchangeRateUnavailableException(String baseCurrency, String quoteCurrency) {
        super("EXCHANGE_RATE_UNAVAILABLE",
                "Aucun taux de change actif disponible pour la paire " + baseCurrency + "/" + quoteCurrency,
                HttpStatus.SERVICE_UNAVAILABLE);
    }
}
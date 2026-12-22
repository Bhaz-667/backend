package com.kalos.backend.service;

import com.kalos.backend.entity.ExchangeRate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

public interface ExchangeRateService {

    /** Retourne l'entité complète du taux actif pour la paire donnée (ex: USDT/XOF). */
    ExchangeRate getActiveRate(String baseCurrency, String quoteCurrency);

    /** Raccourci pratique quand seule la valeur numérique du taux est nécessaire. */
    default BigDecimal getActiveRateValue(String baseCurrency, String quoteCurrency) {
        return getActiveRate(baseCurrency, quoteCurrency).getRate();
    }

    /** Horodatage d'activation du taux actif USDT/XOF sans lever d'exception s'il est périmé. */
    Optional<Instant> findActiveRateFetchedAt();
}
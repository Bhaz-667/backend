package com.kalos.backend.service.admin.gateway;

import java.time.Instant;
import java.util.Optional;

public interface ExchangeRateHealthGateway {
    /** Date de récupération du taux USD/XOF actif, ou vide si aucun taux n'est disponible. */
    Optional<Instant> activeRateFetchedAt();
}
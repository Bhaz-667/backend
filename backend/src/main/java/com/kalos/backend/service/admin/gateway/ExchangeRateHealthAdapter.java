package com.kalos.backend.service.admin.gateway;

import com.kalos.backend.service.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class ExchangeRateHealthAdapter implements ExchangeRateHealthGateway {

    private final ExchangeRateService exchangeRateService;

    @Override
    public Optional<Instant> activeRateFetchedAt() {
        // ALIGN-E1 : adaptez à la signature réelle d'ExchangeRateService. Il faut seulement la date du taux actif ;
        // surtout PAS l'appel qui lève le 503 « taux périmé » : on observe la fraîcheur, on ne la fait pas respecter ici.
        return exchangeRateService.findActiveRateFetchedAt();
    }
}
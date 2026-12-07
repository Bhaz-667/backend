package com.kalos.backend.client.frankfurter;

import com.kalos.backend.client.frankfurter.dto.FrankfurterRateResponse;
import com.kalos.backend.exception.ExternalProviderException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Client bas niveau vers l'API publique Frankfurter. Seul le back-end l'appelle : le mobile
 * ne contacte jamais Frankfurter, il lit le taux stocké via /api/v1/exchange-rates/current.
 */
@Component
@Slf4j
public class FrankfurterRateClient {

    private static final String PROVIDER = "Frankfurter";

    private final RestClient frankfurterRestClient;

    public FrankfurterRateClient(@Qualifier("frankfurterRestClient") RestClient frankfurterRestClient) {
        this.frankfurterRestClient = frankfurterRestClient;
    }

    public FrankfurterRateResponse fetchRate(String baseCurrency, String quoteCurrency) {
        FrankfurterRateResponse response;
        try {
            response = frankfurterRestClient.get()
                    .uri("/v2/rate/{base}/{quote}", baseCurrency.toLowerCase(), quoteCurrency.toLowerCase())
                    .retrieve()
                    .body(FrankfurterRateResponse.class);
        } catch (RestClientException ex) {
            // Couvre erreurs réseau, timeouts et codes 4xx/5xx (dont le 422 pour une devise invalide).
            throw new ExternalProviderException(PROVIDER,
                    "Échec de l'appel pour la paire " + baseCurrency + "/" + quoteCurrency, ex);
        }

        if (response == null) {
            throw new ExternalProviderException(PROVIDER, "Réponse vide reçue de l'API");
        }
        return response;
    }
}
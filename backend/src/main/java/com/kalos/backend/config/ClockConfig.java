package com.kalos.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/**
 * Horloge unique de l'application (UTC). Injectée plutôt que d'appeler Instant.now() en dur
 * dans la logique de fraîcheur des taux : permet de la figer dans les tests (Étape 10).
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}
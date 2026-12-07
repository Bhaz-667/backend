package com.kalos.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Active le support @Scheduled de Spring, nécessaire ici pour le nettoyage périodique
 * des compteurs de rate limiting, et réutilisé tel quel à l'Étape 8 pour les jobs métier
 * (expiration des transactions, purge des clés d'idempotence).
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Politiques de limitation de débit (Rate Limiting) séparées par surface d'exposition :
 * - "mobile" : trafic public issu de l'application Flutter (identifié par IP).
 * - "webhook" : trafic entrant de CoinPayments/PayDunya.
 * - "adminAuth" : endpoints d'authentification du back-office (login, TOTP, refresh).
 * - "admin" : endpoints authentifiés du back-office web.
 */
@Component
@ConfigurationProperties(prefix = "kalos.rate-limit")
@Getter
@Setter
public class RateLimitProperties {

    private Policy mobile = new Policy(30, 30, 60);
    private Policy webhook = new Policy(120, 120, 60);
    private Policy adminAuth = new Policy(20, 20, 60);
    private Policy admin = new Policy(120, 120, 60);

    @Getter
    @Setter
    public static class Policy {
        /** Nombre maximum de requêtes autorisées en rafale (taille du seau). */
        private long capacity;
        /** Nombre de jetons réinjectés à chaque période de recharge. */
        private long refillTokens;
        /** Durée de la période de recharge, en secondes. */
        private long refillPeriodSeconds;

        public Policy() {
        }

        public Policy(long capacity, long refillTokens, long refillPeriodSeconds) {
            this.capacity = capacity;
            this.refillTokens = refillTokens;
            this.refillPeriodSeconds = refillPeriodSeconds;
        }
    }
}
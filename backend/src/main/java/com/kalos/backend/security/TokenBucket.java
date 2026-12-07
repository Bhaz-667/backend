package com.kalos.backend.security;

import java.time.Duration;
import java.time.Instant;

/**
 * Implémentation minimale et autonome de l'algorithme du seau à jetons (token bucket),
 * volontairement sans dépendance externe (type Bucket4j) pour garder ce composant
 * critique de sécurité entièrement auditable dans ce fichier unique.
 *
 * Thread-safe par synchronisation de méthode : le volume de contention attendu (un seul
 * bucket par IP, appels courts) rend ce choix largement suffisant en pratique.
 */
class TokenBucket {

    private final double capacity;
    private final double refillTokensPerNano;

    private double availableTokens;
    private Instant lastRefillTimestamp;

    TokenBucket(long capacity, long refillTokens, Duration refillPeriod) {
        this.capacity = capacity;
        this.refillTokensPerNano = refillTokens / (double) refillPeriod.toNanos();
        this.availableTokens = capacity;
        this.lastRefillTimestamp = Instant.now();
    }

    synchronized boolean tryConsume() {
        refill();
        if (availableTokens >= 1.0) {
            availableTokens -= 1.0;
            return true;
        }
        return false;
    }

    synchronized boolean isIdleSince(Instant threshold) {
        return lastRefillTimestamp.isBefore(threshold);
    }

    private void refill() {
        Instant now = Instant.now();
        long elapsedNanos = Duration.between(lastRefillTimestamp, now).toNanos();
        if (elapsedNanos <= 0) {
            return;
        }
        double tokensToAdd = elapsedNanos * refillTokensPerNano;
        if (tokensToAdd > 0) {
            availableTokens = Math.min(capacity, availableTokens + tokensToAdd);
            lastRefillTimestamp = now;
        }
    }
}
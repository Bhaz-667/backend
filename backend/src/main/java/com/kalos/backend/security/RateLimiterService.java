package com.kalos.backend.security;

public interface RateLimiterService {

    /** Retourne true si la requête est autorisée (un jeton a pu être consommé), false si la limite est atteinte. */
    boolean tryConsume(RateLimitPolicyType policyType, String key);
}
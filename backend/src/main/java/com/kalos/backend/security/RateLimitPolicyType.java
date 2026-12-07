package com.kalos.backend.security;

public enum RateLimitPolicyType {
    MOBILE_PUBLIC,
    WEBHOOK,
    /** Routes qui portent des identifiants (login, refresh, enrôlement TOTP) : plus strictes. */
    ADMIN_AUTH,
    /** Autres routes du back-office. */
    ADMIN
}
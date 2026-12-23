package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuration CORS des clients web (back-office Angular et Flutter Web).
 * Les origines sont surchargeables par environnement via les variables
 * KALOS_CORS_ALLOWED_ORIGINS et KALOS_CORS_ALLOWED_ORIGIN_PATTERNS.
 */
@Component
@ConfigurationProperties(prefix = "kalos.cors")
@Getter
@Setter
public class CorsProperties {

    private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:4200"));
    private List<String> allowedOriginPatterns = new ArrayList<>(List.of(
            "http://localhost:*",
            "http://127.0.0.1:*"
    ));
    private List<String> allowedMethods = new ArrayList<>(List.of(
            "GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"
    ));
    private List<String> allowedHeaders = new ArrayList<>(List.of(
            "Authorization", "Content-Type", "Idempotency-Key", "Accept", "ngrok-skip-browser-warning"
    ));
    private List<String> exposedHeaders = new ArrayList<>(List.of("Retry-After"));
    private boolean allowCredentials = true;
    private long maxAge = 3600;
}

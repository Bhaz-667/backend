package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "kalos.frankfurter")
@Getter
@Setter
public class FrankfurterProperties {

    /** URL de base de l'API publique Frankfurter (sans clé d'API). Le chemin /v2/rate/... est ajouté par le client. */
    private String baseUrl;
}
package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Liste des chemins exacts pour lesquels le header Idempotency-Key est obligatoire sur
 * les méthodes mutatives (POST/PUT/PATCH). Externalisé en configuration plutôt que codé
 * en dur, pour permettre l'ajout futur d'un nouvel endpoint sensible (ex: annulation
 * manuelle d'une transaction) sans modification de code.
 */
@Component
@ConfigurationProperties(prefix = "kalos.idempotency-enforcement")
@Getter
@Setter
public class IdempotencyEnforcementProperties {

    private List<String> protectedPaths = List.of("/api/v1/transactions");
}
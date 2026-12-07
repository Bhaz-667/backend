package com.kalos.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Active l'alimentation automatique de createdAt/updatedAt (BaseAuditableEntity).
 * Sans cette configuration, ces champs restent null et tout INSERT viole les contraintes NOT NULL.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
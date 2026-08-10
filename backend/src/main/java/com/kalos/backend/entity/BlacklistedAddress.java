package com.kalos.backend.entity;

import com.kalos.backend.enums.BlacklistEntityType;
import com.kalos.backend.enums.BlacklistSeverity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;

/**
 * Registre anti-fraude : adresses wallet, numéros de téléphone ou IP bloqués.
 * Consulté systématiquement avant la création d'une transaction et avant tout versement.
 */
@Entity
@Table(
        name = "blacklisted_addresses",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_blacklist_type_value", columnNames = {"entity_type", "value"}
        ),
        indexes = @Index(name = "idx_blacklist_value", columnList = "value")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class BlacklistedAddress extends BaseAuditableEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "entity_type", nullable = false, length = 20)
    private BlacklistEntityType entityType;

    /** Valeur bloquée : adresse wallet, numéro E.164, ou adresse IP selon entityType. */
    @NotBlank
    @Column(name = "value", nullable = false, length = 100)
    private String value;

    @NotBlank
    @Column(name = "reason", nullable = false, length = 500)
    private String reason;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "severity", nullable = false, length = 20)
    private BlacklistSeverity severity;

    /** Identifiant de l'agent/admin ou du système automatique ayant ajouté l'entrée. */
    @Column(name = "added_by", length = 100)
    private String addedBy;

    @NotNull
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    /** Blocage temporaire optionnel ; null = blocage permanent tant que isActive = true. */
    @Column(name = "expires_at")
    private Instant expiresAt;
}
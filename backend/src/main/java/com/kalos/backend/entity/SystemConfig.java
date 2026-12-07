package com.kalos.backend.entity;

import com.kalos.backend.enums.ConfigValueType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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

/**
 * Paramètres dynamiques globaux du système, modifiables sans redéploiement.
 *
 * IMPORTANT : configValue est un String simple (PAS @Lob). L'annotation @Lob pousse Hibernate
 * à utiliser l'API Large Object de PostgreSQL (OID, table pg_largeobject), incompatible avec
 * une colonne TEXT classique telle que définie dans V1__init_schema.sql — c'était la cause
 * exacte de l'erreur "Large Object X n'existe pas" rencontrée sur /transactions/quote.
 */
@Entity
@Table(
        name = "system_configs",
        uniqueConstraints = @UniqueConstraint(name = "uk_system_config_key", columnNames = "config_key")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class SystemConfig extends BaseAuditableEntity {

    @NotBlank
    @Column(name = "config_key", nullable = false, length = 100)
    private String configKey;

    @NotNull
    @Column(name = "config_value", nullable = false, columnDefinition = "TEXT")
    private String configValue;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "value_type", nullable = false, length = 20)
    private ConfigValueType valueType;

    @Column(name = "description", length = 500)
    private String description;

    @NotNull
    @Column(name = "is_editable", nullable = false)
    @Builder.Default
    private Boolean isEditable = true;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;
}
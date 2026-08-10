package com.kalos.backend.entity;

import com.kalos.backend.enums.ConfigValueType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Lob;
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
 * Ex: MIN_TRANSACTION_AMOUNT_FCFA = 100, MAX_TRANSACTION_AMOUNT_FCFA = 200000,
 *     DEPOSIT_TIMEOUT_MINUTES = 30, COMMISSION_RATE_PERCENT = 1.5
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
    @Lob
    @Column(name = "config_value", nullable = false)
    private String configValue;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "value_type", nullable = false, length = 20)
    private ConfigValueType valueType;

    @Column(name = "description", length = 500)
    private String description;

    /** Empêche la modification en base d'un paramètre critique via un back-office non habilité. */
    @NotNull
    @Column(name = "is_editable", nullable = false)
    @Builder.Default
    private Boolean isEditable = true;

    /** Identifiant (ex: email admin) de la dernière personne ayant modifié ce paramètre — traçabilité. */
    @Column(name = "updated_by", length = 100)
    private String updatedBy;
}
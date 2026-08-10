package com.kalos.backend.entity;

import com.kalos.backend.enums.CryptoNetworkCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * Configuration dynamique d'un réseau blockchain supporté pour le dépôt USDT.
 * Permet d'activer/désactiver un réseau et d'ajuster ses paramètres sans redéploiement.
 */
@Entity
@Table(
        name = "crypto_networks",
        uniqueConstraints = @UniqueConstraint(name = "uk_crypto_network_code", columnNames = "network_code")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class CryptoNetwork extends BaseAuditableEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "network_code", nullable = false, length = 20)
    private CryptoNetworkCode networkCode;

    @NotBlank
    @Column(name = "display_name", nullable = false, length = 60)
    private String displayName;

    /** Identifiant technique de la chaîne (ex: 195 pour Tron mainnet, 56 pour BSC). */
    @Column(name = "chain_id", length = 20)
    private String chainId;

    /** Adresse du smart contract du token USDT sur ce réseau. */
    @NotBlank
    @Column(name = "contract_address", nullable = false, length = 100)
    private String contractAddress;

    /** Nombre de confirmations on-chain exigées avant de considérer le dépôt comme définitif. */
    @NotNull
    @PositiveOrZero
    @Column(name = "confirmations_required", nullable = false)
    private Integer confirmationsRequired;

    /** Estimation des frais réseau (en USDT) affichée à l'utilisateur, mise à jour périodiquement. */
    @NotNull
    @PositiveOrZero
    @Column(name = "estimated_network_fee", nullable = false, precision = 19, scale = 6)
    private BigDecimal estimatedNetworkFee;

    /** Montant minimum de dépôt accepté sur ce réseau, en USDT. */
    @NotNull
    @Column(name = "min_deposit_usdt", nullable = false, precision = 19, scale = 6)
    private BigDecimal minDepositUsdt;

    /** Montant maximum de dépôt accepté sur ce réseau, en USDT. */
    @NotNull
    @Column(name = "max_deposit_usdt", nullable = false, precision = 19, scale = 6)
    private BigDecimal maxDepositUsdt;

    /** Gabarit d'URL vers l'explorateur blockchain, ex: "https://tronscan.org/#/transaction/{txHash}". */
    @Column(name = "explorer_url_template", length = 255)
    private String explorerUrlTemplate;

    /** Permet de désactiver un réseau instantanément (maintenance, incident, congestion). */
    @NotNull
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
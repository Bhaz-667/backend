package com.kalos.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/**
 * Historique des taux de change appliqués (ex: 1 USDT = 583,67 XOF).
 * Chaque transaction fige le taux appliqué à l'instant T (Transaction.exchangeRateApplied).
 *
 * rateDate est la date de PUBLICATION du taux chez le fournisseur (distincte de effectiveFrom,
 * qui est l'instant de notre activation) : c'est elle qui sert à mesurer la péremption du taux.
 */
@Entity
@Table(
        name = "exchange_rates",
        indexes = {
                @Index(name = "idx_exchange_rate_pair_active", columnList = "base_currency, quote_currency, is_active"),
                @Index(name = "idx_exchange_rate_effective_from", columnList = "effective_from")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class ExchangeRate extends BaseAuditableEntity {

    @NotBlank
    @Column(name = "base_currency", nullable = false, length = 10)
    private String baseCurrency;

    @NotBlank
    @Column(name = "quote_currency", nullable = false, length = 10)
    private String quoteCurrency;

    /** 1 unité de baseCurrency = rate unités de quoteCurrency. */
    @NotNull
    @Positive
    @Column(name = "rate", nullable = false, precision = 19, scale = 6)
    private BigDecimal rate;

    /** Source du taux (ex: "FRANKFURTER", "MANUAL_ADMIN"). */
    @NotBlank
    @Column(name = "source", nullable = false, length = 50)
    private String source;

    @Column(name = "spread_margin", precision = 6, scale = 4)
    private BigDecimal spreadMargin;

    /** Date de publication du taux chez le fournisseur ; base de la règle de fraîcheur. */
    @NotNull
    @Column(name = "rate_date", nullable = false)
    private LocalDate rateDate;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    /** Null tant que ce taux est le taux courant en vigueur. */
    @Column(name = "effective_to")
    private Instant effectiveTo;

    @NotNull
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
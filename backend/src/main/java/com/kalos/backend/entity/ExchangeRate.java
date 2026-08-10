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

/**
 * Historique des taux de change appliqués (ex: 1 USDT = 610 FCFA).
 * Chaque transaction fige le taux appliqué à l'instant T (voir Transaction.exchangeRateApplied)
 * pour rester auditable même si le taux évolue ensuite.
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

    /** Devise de base, ex: "USDT". */
    @NotBlank
    @Column(name = "base_currency", nullable = false, length = 10)
    private String baseCurrency;

    /** Devise cible, ex: "XOF" (code ISO du FCFA). */
    @NotBlank
    @Column(name = "quote_currency", nullable = false, length = 10)
    private String quoteCurrency;

    /** Taux de change : 1 unité de baseCurrency = rate unités de quoteCurrency. */
    @NotNull
    @Positive
    @Column(name = "rate", nullable = false, precision = 19, scale = 6)
    private BigDecimal rate;

    /** Source du taux (ex: "TATUM", "MANUAL_ADMIN", "BINANCE_ORACLE"). */
    @NotBlank
    @Column(name = "source", nullable = false, length = 50)
    private String source;

    /** Marge/spread appliquée par KALOS sur le taux brut du marché, en pourcentage (ex: 0.015 = 1.5%). */
    @Column(name = "spread_margin", precision = 6, scale = 4)
    private BigDecimal spreadMargin;

    @NotNull
    @Column(name = "effective_from", nullable = false)
    private Instant effectiveFrom;

    /** Null tant que ce taux est le taux courant en vigueur. */
    @Column(name = "effective_to")
    private Instant effectiveTo;

    /** Un seul taux actif par paire de devises à un instant donné (contrôle applicatif + index). */
    @NotNull
    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;
}
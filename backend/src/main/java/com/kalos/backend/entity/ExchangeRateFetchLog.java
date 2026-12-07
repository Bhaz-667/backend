package com.kalos.backend.entity;

import com.kalos.backend.enums.ExchangeRateFetchStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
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
 * Journal d'une tentative de synchronisation du taux de change. Une ligne par tentative,
 * succès comme échec : c'est la trace d'audit qui permet de comprendre pourquoi un taux est périmé.
 */
@Entity
@Table(
        name = "exchange_rate_fetch_logs",
        indexes = {
                @Index(name = "idx_fetch_log_attempted_at", columnList = "attempted_at"),
                @Index(name = "idx_fetch_log_status_attempted_at", columnList = "status, attempted_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class ExchangeRateFetchLog extends BaseAuditableEntity {

    @NotBlank
    @Column(name = "provider", nullable = false, length = 30)
    private String provider;

    /** Paire demandée au fournisseur (ex: USD / XOF), pas la paire interne USDT / XOF. */
    @NotBlank
    @Column(name = "base_currency", nullable = false, length = 10)
    private String baseCurrency;

    @NotBlank
    @Column(name = "quote_currency", nullable = false, length = 10)
    private String quoteCurrency;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ExchangeRateFetchStatus status;

    @Column(name = "fetched_rate", precision = 19, scale = 6)
    private BigDecimal fetchedRate;

    @Column(name = "rate_date")
    private LocalDate rateDate;

    @Column(name = "error_message", length = 1000)
    private String errorMessage;

    @Column(name = "duration_ms")
    private Long durationMs;

    @NotNull
    @Column(name = "attempted_at", nullable = false)
    private Instant attemptedAt;
}
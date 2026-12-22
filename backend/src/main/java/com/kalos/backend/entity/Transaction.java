package com.kalos.backend.entity;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.PayoutAggregator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entité pivot du système KALOS.
 */
@Entity
@Table(
        name = "transactions",
        uniqueConstraints = @UniqueConstraint(name = "uk_transaction_reference", columnNames = "reference"),
        indexes = {
                @Index(name = "idx_transaction_status", columnList = "status"),
                @Index(name = "idx_transaction_deposit_address", columnList = "deposit_address"),
                @Index(name = "idx_transaction_on_chain_tx_hash", columnList = "on_chain_tx_hash"),
                @Index(name = "idx_transaction_expires_at", columnList = "expires_at"),
                @Index(name = "idx_transaction_direction", columnList = "direction"),
                @Index(name = "idx_transaction_payer_phone", columnList = "payer_phone_number")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"cryptoNetwork", "ledgerEntries", "webhookLogs"})
public class Transaction extends BaseAuditableEntity {

    @Column(name = "reference", nullable = false, length = 20)
    private String reference;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 30)
    private TransactionDirection direction;

    // --- Montants ---

    @NotNull
    @Positive
    @Column(name = "amount_fcfa", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountFcfa;

    @NotNull
    @Positive
    @Column(name = "amount_usdt", nullable = false, precision = 19, scale = 6)
    private BigDecimal amountUsdt;

    @NotNull
    @Positive
    @Column(name = "exchange_rate_applied", nullable = false, precision = 19, scale = 6)
    private BigDecimal exchangeRateApplied;

    @Column(name = "commission_fcfa", precision = 15, scale = 2)
    private BigDecimal commissionFcfa;

    @Column(name = "commission_usdt", precision = 19, scale = 6)
    private BigDecimal commissionUsdt;

    @Column(name = "net_payout_fcfa", precision = 15, scale = 2)
    private BigDecimal netPayoutFcfa;

    // --- Volet blockchain / dépôt ---

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crypto_network_id", nullable = false)
    private CryptoNetwork cryptoNetwork;

    @Column(name = "deposit_address", length = 100)
    private String depositAddress;

    @Column(name = "on_chain_tx_hash", length = 100)
    private String onChainTxHash;

    @Column(name = "current_confirmations")
    @Builder.Default
    private Integer currentConfirmations = 0;

    @Column(name = "required_confirmations")
    private Integer requiredConfirmations;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "deposit_received_usdt", precision = 19, scale = 6)
    private BigDecimal depositReceivedUsdt;

    @Column(name = "payout_requested_at")
    private Instant payoutRequestedAt;

    // --- Volet Mobile Money / versement (Flux 1) ---

    @Column(name = "destination_phone_number", nullable = true, length = 20)
    private String destinationPhoneNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mobile_money_operator", nullable = false, length = 20)
    private MobileMoneyOperator mobileMoneyOperator;

    @Enumerated(EnumType.STRING)
    @Column(name = "payout_aggregator", length = 20)
    private PayoutAggregator payoutAggregator;

    @Column(name = "payout_provider_reference", length = 100)
    private String payoutProviderReference;

    // --- Flux 2 (Mobile Money -> Crypto) ---

    /** Numéro Mobile Money qui PAIE (Flux 2). Pour le Flux 1, le numéro bénéficiaire reste destinationPhoneNumber. */
    @Column(name = "payer_phone_number", length = 20)
    private String payerPhoneNumber;

    /** Adresse USDT de l'utilisateur qui reçoit les fonds (Flux 2). */
    @Column(name = "reception_address", length = 100)
    private String receptionAddress;

    /** USDT effectivement envoyés à l'utilisateur : brut - commission - frais réseau déduits (Flux 2). */
    @Column(name = "net_payout_usdt", precision = 19, scale = 6)
    private BigDecimal netPayoutUsdt;

    /** Jeton de la facture de collecte PayDunya. */
    @Column(name = "collect_token", length = 100)
    private String collectToken;

    @Column(name = "collect_requested_at")
    private Instant collectRequestedAt;

    /** Posé avant l'appel create_withdrawal : s'il est non nul sans identifiant de retrait, l'état est ambigu. */
    @Column(name = "crypto_payout_attempted_at")
    private Instant cryptoPayoutAttemptedAt;

    // --- Suivi du remboursement exécuté par un administrateur (Phase F) ---

    @Column(name = "refund_executed_at")
    private Instant refundExecutedAt;

    /** Référence de preuve du remboursement : transaction Mobile Money (Flux 2) ou hash on-chain (Flux 1). */
    @Column(name = "refund_proof_reference", length = 100)
    private String refundProofReference;

    @Column(name = "refund_executed_by")
    private UUID refundExecutedBy;

    // --- Cycle de vie / audit ---

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    @Column(name = "origin_ip_address", length = 45)
    private String originIpAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    // --- Relations ---

    @OneToMany(mappedBy = "transaction", fetch = FetchType.LAZY, cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<TransactionLedger> ledgerEntries = new ArrayList<>();

    @OneToMany(mappedBy = "transaction", fetch = FetchType.LAZY, cascade = jakarta.persistence.CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PaymentWebhookLog> webhookLogs = new ArrayList<>();

    @Transient
    public CryptoNetworkCode getCryptoNetworkCode() {
        return cryptoNetwork != null ? cryptoNetwork.getNetworkCode() : null;
    }
}
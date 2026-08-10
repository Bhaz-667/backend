package com.kalos.backend.entity;


import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.PayoutAggregator;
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
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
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
import java.util.ArrayList;
import java.util.List;

/**
 * Entité pivot du système KALOS : représente une opération complète de transfert
 * "Crypto vers Mobile Money", de l'initiation par l'utilisateur (account-less) jusqu'au
 * versement final, en passant par la surveillance on-chain du dépôt USDT.
 *
 * Le champ {@code status} porte la machine à états (voir {@link TransactionStatus}).
 * Le champ {@code version} active le verrouillage optimiste JPA : critique ici car
 * plusieurs acteurs concurrents peuvent tenter de faire transitionner le statut
 * (webhook blockchain, webhook agrégateur, job de scan, job d'expiration).
 */
@Entity
@Table(
        name = "transactions",
        uniqueConstraints = @UniqueConstraint(name = "uk_transaction_reference", columnNames = "reference"),
        indexes = {
                @Index(name = "idx_transaction_status", columnList = "status"),
                @Index(name = "idx_transaction_deposit_address", columnList = "deposit_address"),
                @Index(name = "idx_transaction_on_chain_tx_hash", columnList = "on_chain_tx_hash"),
                @Index(name = "idx_transaction_expires_at", columnList = "expires_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"ledgerEntries", "webhookLogs"})
public class Transaction extends BaseAuditableEntity {

    /** Référence lisible et communicable à l'utilisateur (ex: KAL-7X9K2M), distincte de l'UUID technique. */
    @NotBlank
    @Column(name = "reference", nullable = false, length = 20)
    private String reference;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private TransactionStatus status = TransactionStatus.PENDING;

    // --- Montants ---

    /** Montant saisi par l'utilisateur, en FCFA (borné par SystemConfig : 100 à 200 000). */
    @NotNull
    @Positive
    @Column(name = "amount_fcfa", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountFcfa;

    /** Montant équivalent en USDT que l'utilisateur doit déposer, calculé au taux figé ci-dessous. */
    @NotNull
    @Positive
    @Column(name = "amount_usdt", nullable = false, precision = 19, scale = 6)
    private BigDecimal amountUsdt;

    /** Taux de change figé au moment de la création de la transaction (traçabilité/audit). */
    @NotNull
    @Positive
    @Column(name = "exchange_rate_applied", nullable = false, precision = 19, scale = 6)
    private BigDecimal exchangeRateApplied;

    /** Commission KALOS prélevée sur cette transaction, en FCFA. */
    @Column(name = "commission_fcfa", precision = 15, scale = 2)
    private BigDecimal commissionFcfa;

    /** Montant net réellement versé au bénéficiaire Mobile Money, en FCFA. */
    @Column(name = "net_payout_fcfa", precision = 15, scale = 2)
    private BigDecimal netPayoutFcfa;

    // --- Volet blockchain / dépôt ---

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "crypto_network_id", nullable = false)
    private CryptoNetwork cryptoNetwork;

    /** Adresse de dépôt USDT générée et attribuée à cette transaction. */
    @Column(name = "deposit_address", length = 100)
    private String depositAddress;

    /** Hash de la transaction on-chain détectée sur l'adresse de dépôt. */
    @Column(name = "on_chain_tx_hash", length = 100)
    private String onChainTxHash;

    @Column(name = "current_confirmations")
    @Builder.Default
    private Integer currentConfirmations = 0;

    @Column(name = "required_confirmations")
    private Integer requiredConfirmations;

    /** Date limite pour effectuer le dépôt avant expiration automatique de la transaction. */
    @Column(name = "expires_at")
    private Instant expiresAt;

    // --- Volet Mobile Money / versement ---

    /** Numéro de téléphone bénéficiaire du versement Mobile Money, format E.164. */
    @NotBlank
    @Column(name = "destination_phone_number", nullable = false, length = 20)
    private String destinationPhoneNumber;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "mobile_money_operator", nullable = false, length = 20)
    private MobileMoneyOperator mobileMoneyOperator;

    @Enumerated(EnumType.STRING)
    @Column(name = "payout_aggregator", length = 20)
    private PayoutAggregator payoutAggregator;

    /** Identifiant de la transaction chez l'agrégateur (FedaPay/CinetPay), pour rapprochement. */
    @Column(name = "payout_provider_reference", length = 100)
    private String payoutProviderReference;

    // --- Cycle de vie / audit ---

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "failure_reason", length = 500)
    private String failureReason;

    /** Adresse IP de l'appelant à l'initiation — corrélée à BlacklistedAddress pour l'anti-fraude. */
    @Column(name = "origin_ip_address", length = 45)
    private String originIpAddress;

    @Column(name = "user_agent", length = 255)
    private String userAgent;

    /** Verrouillage optimiste : évite les écrasements concurrents lors des transitions de statut. */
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
}
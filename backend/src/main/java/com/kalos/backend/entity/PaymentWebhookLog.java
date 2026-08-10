 package com.kalos.backend.entity;

import com.kalos.backend.enums.WebhookSource;
import com.kalos.backend.enums.WebhookStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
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
 * Journal brut et immuable de toute interaction entrante avec les API externes
 * (webhooks blockchain Tatum/Bitquery, callbacks agrégateurs FedaPay/CinetPay).
 * Pièce maîtresse de l'auditabilité : on ne modifie jamais une ligne, on n'en ajoute que.
 */
@Entity
@Table(
        name = "payment_webhook_logs",
        indexes = {
                @Index(name = "idx_webhook_log_source_status", columnList = "source, status"),
                @Index(name = "idx_webhook_log_received_at", columnList = "received_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"rawPayload"})
public class PaymentWebhookLog extends BaseAuditableEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private WebhookSource source;

    /** Type d'événement tel que reçu du fournisseur, ex: "ADDRESS_TRANSACTION", "payout.succeeded". */
    @Column(name = "event_type", length = 100)
    private String eventType;

    /** Lien vers la transaction KALOS concernée, si identifiable dès la réception. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    /** Corps brut intégral de la requête reçue (JSON), conservé tel quel sans transformation. */
    @NotBlank
    @Lob
    @Column(name = "raw_payload", nullable = false)
    private String rawPayload;

    /** En-têtes HTTP pertinents (signature, timestamp) sérialisés en JSON, pour audit de sécurité. */
    @Lob
    @Column(name = "http_headers")
    private String httpHeaders;

    /** Adresse IP source de l'appel entrant. */
    @Column(name = "origin_ip_address", length = 45)
    private String originIpAddress;

    /** Résultat de la vérification de signature HMAC/secret du webhook. */
    @Column(name = "signature_valid")
    private Boolean signatureValid;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private WebhookStatus status = WebhookStatus.RECEIVED;

    /** Message d'erreur en cas d'échec de traitement, pour investigation. */
    @Column(name = "processing_error", length = 1000)
    private String processingError;

    @NotNull
    @Column(name = "received_at", nullable = false)
    @Builder.Default
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;
}
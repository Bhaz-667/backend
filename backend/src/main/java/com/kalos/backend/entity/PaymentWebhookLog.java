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
 * Journal brut et immuable de toute interaction entrante avec les API externes.
 *
 * rawPayload et httpHeaders sont des String simples (PAS @Lob), pour la même raison que
 * SystemConfig.configValue : ce sont des colonnes TEXT PostgreSQL classiques, pas des
 * Large Objects. @Lob y provoquait l'erreur "Large Object X n'existe pas".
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
@ToString(callSuper = true, exclude = {"transaction", "rawPayload", "httpHeaders"})
public class PaymentWebhookLog extends BaseAuditableEntity {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "source", nullable = false, length = 20)
    private WebhookSource source;

    @Column(name = "event_type", length = 100)
    private String eventType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    @NotBlank
    @Column(name = "raw_payload", nullable = false, columnDefinition = "TEXT")
    private String rawPayload;

    @Column(name = "http_headers", columnDefinition = "TEXT")
    private String httpHeaders;

    @Column(name = "origin_ip_address", length = 45)
    private String originIpAddress;

    @Column(name = "signature_valid")
    private Boolean signatureValid;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 30)
    @Builder.Default
    private WebhookStatus status = WebhookStatus.RECEIVED;

    @Column(name = "processing_error", length = 1000)
    private String processingError;

    @NotNull
    @Column(name = "received_at", nullable = false)
    @Builder.Default
    private Instant receivedAt = Instant.now();

    @Column(name = "processed_at")
    private Instant processedAt;
}
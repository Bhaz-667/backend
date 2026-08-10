package com.kalos.backend.entity;

import com.kalos.backend.enums.IdempotencyStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.OneToOne;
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

import java.time.Instant;

/**
 * Protection contre les doubles requêtes / doubles transactions, essentielle dans un système
 * account-less où l'on ne peut pas s'appuyer sur une session utilisateur pour dédupliquer.
 * La clé est fournie par le client (header "Idempotency-Key") à chaque appel sensible
 * (ex: initiation de transaction, déclenchement de paiement).
 */
@Entity
@Table(
        name = "idempotency_keys",
        uniqueConstraints = @UniqueConstraint(name = "uk_idempotency_key_value", columnNames = "key_value")
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"responseBody"})
public class IdempotencyKey extends BaseAuditableEntity {

    @NotBlank
    @Column(name = "key_value", nullable = false, length = 100)
    private String keyValue;

    /** Empreinte SHA-256 du corps de la requête initiale : détecte une réutilisation de clé avec un payload différent (conflit). */
    @NotBlank
    @Column(name = "request_hash", nullable = false, length = 64)
    private String requestHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private IdempotencyStatus status = IdempotencyStatus.IN_PROGRESS;

    /** Code HTTP de la réponse originale, rejoué tel quel en cas de requête dupliquée. */
    @Column(name = "response_status_code")
    private Integer responseStatusCode;

    /** Corps de la réponse originale (JSON), rejoué tel quel en cas de requête dupliquée. */
    @Column(name = "response_body", columnDefinition = "TEXT")
    private String responseBody;

    /** Transaction créée par la requête originale, s'il y a lieu. */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "transaction_id")
    private Transaction transaction;

    /** Date d'expiration de la clé : passé ce délai, la même clé peut être réutilisée pour une nouvelle opération. */
    @NotNull
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
}
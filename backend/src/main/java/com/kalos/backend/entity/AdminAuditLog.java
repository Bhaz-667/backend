package com.kalos.backend.entity;

import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

import java.time.Instant;
import java.util.UUID;

/** Entrée d'audit immuable : aucun setter, @Immutable côté Hibernate, trigger d'interdiction côté PostgreSQL. */
@Entity
@Immutable
@Table(name = "admin_audit_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Builder
public class AdminAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "admin_id", updatable = false)
    private UUID adminId;

    /** Copie de l'e-mail au moment de l'action : la trace reste lisible même si le compte change ou disparaît. */
    @Column(name = "admin_email", length = 180, updatable = false)
    private String adminEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 40, updatable = false)
    private AuditActionType actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", nullable = false, length = 10, updatable = false)
    private AuditOutcome outcome;

    @Column(name = "target_entity", length = 40, updatable = false)
    private String targetEntity;

    @Column(name = "target_entity_id", length = 100, updatable = false)
    private String targetEntityId;

    @Column(name = "old_value_json", columnDefinition = "TEXT", updatable = false)
    private String oldValueJson;

    @Column(name = "new_value_json", columnDefinition = "TEXT", updatable = false)
    private String newValueJson;

    @Column(name = "reason", length = 500, updatable = false)
    private String reason;

    @Column(name = "ip_address", length = 45, updatable = false)
    private String ipAddress;

    @Column(name = "user_agent", length = 255, updatable = false)
    private String userAgent;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
package com.kalos.backend.entity;

import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AdminStatus;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

/**
 * Compte du back-office. Le hash du mot de passe et le secret TOTP sont exclus du toString : ils ne doivent
 * jamais apparaître dans un log.
 */
@Entity
@Table(name = "admin_users")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true, exclude = {"passwordHash", "totpSecretEncrypted"})
public class AdminUser extends BaseAuditableEntity {

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @NotBlank
    @Column(name = "full_name", nullable = false, length = 120)
    private String fullName;

    /** Toujours stocké en minuscules (l'unicité en base est insensible à la casse). */
    @NotBlank
    @Email
    @Column(name = "email", nullable = false, length = 180)
    private String email;

    @NotBlank
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private AdminStatus status = AdminStatus.ACTIVE;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "admin_roles", joinColumns = @JoinColumn(name = "admin_user_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 30)
    @Builder.Default
    private Set<AdminRole> roles = new HashSet<>();

    /** Secret TOTP chiffré (AES-256-GCM, voir AesGcmSecretCipher), lié à l'identifiant du compte. */
    @Column(name = "totp_secret_encrypted", columnDefinition = "TEXT")
    private String totpSecretEncrypted;

    @Column(name = "totp_enrolled", nullable = false)
    @Builder.Default
    private boolean totpEnrolled = false;

    /** Dernier pas TOTP accepté : un code ne peut servir qu'une fois. */
    @Column(name = "last_totp_step")
    private Long lastTotpStep;

    @Column(name = "failed_login_attempts", nullable = false)
    @Builder.Default
    private int failedLoginAttempts = 0;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    @Column(name = "last_login_ip", length = 45)
    private String lastLoginIp;

    @Column(name = "password_changed_at")
    private Instant passwordChangedAt;

    public boolean isLocked(Instant now) {
        return lockedUntil != null && lockedUntil.isAfter(now);
    }

    public boolean isActive() {
        return status == AdminStatus.ACTIVE;
    }
}
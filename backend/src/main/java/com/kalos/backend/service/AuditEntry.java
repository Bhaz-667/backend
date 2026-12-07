package com.kalos.backend.service;

import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;

import java.util.UUID;

/**
 * Description d'une action à tracer. oldValue / newValue sont sérialisés en JSON : n'y mettre aucun secret
 * (mot de passe, jeton, secret TOTP, clé fournisseur).
 */
public record AuditEntry(
        UUID adminId,
        String adminEmail,
        AuditActionType actionType,
        AuditOutcome outcome,
        String targetEntity,
        String targetEntityId,
        Object oldValue,
        Object newValue,
        String reason,
        AdminRequestContext context
) {

    public static AuditEntry of(AdminPrincipal actor, AuditActionType type, AuditOutcome outcome,
                                String targetEntity, String targetEntityId,
                                Object oldValue, Object newValue, String reason, AdminRequestContext context) {
        return new AuditEntry(actor == null ? null : actor.id(), actor == null ? null : actor.email(),
                type, outcome, targetEntity, targetEntityId, oldValue, newValue, reason, context);
    }

    /** Événement sans acteur authentifié (tentative de connexion échouée) : l'e-mail saisi est conservé tel quel. */
    public static AuditEntry anonymous(String attemptedEmail, AuditActionType type, AuditOutcome outcome,
                                       String reason, AdminRequestContext context) {
        return new AuditEntry(null, attemptedEmail, type, outcome, "ADMIN_USER", null, null, null, reason, context);
    }
}
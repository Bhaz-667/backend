package com.kalos.backend.service;

import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;

import java.time.Instant;
import java.util.UUID;

/** Tous les champs sont optionnels, sauf la période (bornée côté contrôleur pour éviter les scans complets). */
public record AuditSearchCriteria(
        UUID adminId,
        AuditActionType actionType,
        AuditOutcome outcome,
        String targetEntity,
        String targetEntityId,
        Instant from,
        Instant to
) {
}
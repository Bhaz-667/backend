// StatusHistoryEntryResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.AuditActionType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;

@Schema(description = "Événement d'une transition ou d'une résolution décidée depuis le back-office (hors transitions automatiques)")
public record StatusHistoryEntryResponse(
    Instant at, AuditActionType action, String adminEmail,
    String fromStatus, String toStatus, String reason, String correlationId
) {
}
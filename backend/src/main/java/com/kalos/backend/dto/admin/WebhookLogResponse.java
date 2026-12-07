// WebhookLogResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

@Schema(description = "Journal de webhook. Les en-têtes HTTP (signatures) ne sont jamais exposés.")
public record WebhookLogResponse(
    UUID id, String source, String status, Instant receivedAt,
    @Schema(description = "Corps brut : réservé à SUPER_ADMIN et FINANCE_OPERATOR, null sinon") String rawPayload
) {
}
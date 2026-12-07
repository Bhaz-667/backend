// AdminTransactionActionResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.RefundState;
import com.kalos.backend.enums.TransactionStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.UUID;

public record AdminTransactionActionResponse(
    String reference,
    TransactionStatus previousStatus,
    TransactionStatus status,
    @Schema(description = "true si la commande avait déjà été appliquée : aucune écriture supplémentaire n'a été faite") boolean replayed,
    RefundState refundState,
    boolean refundExecuted,
    Instant refundExecutedAt,
    UUID auditLogId,
    String correlationId
) {
}
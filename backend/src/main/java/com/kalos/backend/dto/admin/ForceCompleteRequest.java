// ForceCompleteRequest.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Résolution positive d'un cas ambigu après vérification humaine chez le fournisseur")
public record ForceCompleteRequest(
    @NotBlank @Size(max = 500) String reason,
    @Schema(description = "Référence du déboursement (Flux 1) ou identifiant du retrait CoinPayments (Flux 2). Obligatoire.")
    @Size(max = 100) String payoutProviderReference,
    @Schema(description = "Hash on-chain du retrait sortant. Obligatoire en Flux 2 ; ignoré s'il existe déjà en Flux 1.")
    @Size(max = 100) String onChainTxHash
) {
}
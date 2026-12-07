// ProviderStateView.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

public record ProviderStateView(
    String provider,
    ProviderState state,
    @Schema(description = "Message expurgé : jamais le texte brut d'une erreur fournisseur") String message
) {
}
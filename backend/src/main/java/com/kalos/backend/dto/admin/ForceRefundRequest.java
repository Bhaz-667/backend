// ForceRefundRequest.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Résolution négative : l'administrateur confirme qu'aucune sortie de fonds n'est partie")
public record ForceRefundRequest(
    @NotBlank @Size(max = 500) String reason,
    @NotNull @AssertTrue(message = "Vous devez confirmer qu'aucun versement sortant n'a été effectué") Boolean confirmNothingSent
) {
}
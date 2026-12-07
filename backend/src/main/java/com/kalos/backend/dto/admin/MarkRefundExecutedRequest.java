// MarkRefundExecutedRequest.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.RefundProofType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MarkRefundExecutedRequest(
    @NotBlank @Size(max = 500) String reason,
    @Schema(description = "MOBILE_MONEY_TRANSFER (Flux 2) ou ON_CHAIN_TRANSFER (Flux 1) : doit correspondre au flux")
    @NotNull RefundProofType proofType,
    @Schema(description = "Référence du transfert Mobile Money, ou hash on-chain du remboursement") 
    @NotBlank @Size(max = 100) String proofReference,
    @Schema(description = "Opérateur utilisé (Mobile Money) : informatif, conservé dans l'audit") MobileMoneyOperator operator,
    @Schema(description = "Réseau (on-chain) : doit correspondre à celui de la transaction") CryptoNetworkCode network
) {
}
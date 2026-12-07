// ProviderBalancesResponse.java
package com.kalos.backend.dto.admin;

import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

public record ProviderBalancesResponse(
    @Schema(description = "Instant du calcul (les soldes sont mis en cache quelques secondes)") Instant asOf,
    ProviderStateView coinPayments,
    ProviderStateView payDunya,
    List<NetworkLiquidityView> usdtNetworks,
    LiquidityView usdtGlobal,
    LiquidityView xof,
    boolean criticalAlert
) {
}
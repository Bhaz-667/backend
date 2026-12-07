package com.kalos.backend.dto.response;

import com.kalos.backend.enums.CryptoNetworkCode;
import java.math.BigDecimal;

/**
 * Représentation publique d'un réseau blockchain disponible (étape "Choix réseau").
 */
public record CryptoNetworkResponse(
        CryptoNetworkCode networkCode,
        String displayName,
        BigDecimal estimatedNetworkFee,
        long minAmountFcfa,
        long maxAmountFcfa,
        Integer confirmationsRequired,
        Boolean isActive
) {
}
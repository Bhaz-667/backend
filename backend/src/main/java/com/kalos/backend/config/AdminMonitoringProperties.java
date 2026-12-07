package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConfigurationProperties(prefix = "kalos.admin.monitoring")
@Getter
@Setter
public class AdminMonitoringProperties {
    /** Solde USDT minimal souhaité, par réseau et en global. En dessous : alerte critique. */
    private BigDecimal usdtSafetyThreshold = new BigDecimal("50");
    /** Solde minimal souhaité du compte de déboursement PayDunya, en FCFA entiers. */
    private BigDecimal xofSafetyThreshold = new BigDecimal("50000");
    /** Durée de vie du cache des soldes : évite de solliciter les fournisseurs à chaque rafraîchissement du dashboard. */
    private Duration balanceCacheTtl = Duration.ofSeconds(30);
    /** Réseau KALOS -> code de pièce CoinPayments. En sandbox, surcharger par LTCT. */
    private Map<String, String> coinCodes = new LinkedHashMap<>(Map.of(
        "USDT_TRC20", "USDT.TRC20",
        "USDT_BEP20", "USDT.BEP20"));
}
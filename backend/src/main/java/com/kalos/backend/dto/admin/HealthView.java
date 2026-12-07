// HealthView.java
package com.kalos.backend.dto.admin;

public record HealthView(ProviderState coinPayments, ProviderState payDunya, RateHealthView exchangeRate,
                         boolean criticalLiquidityAlert) {
}
package com.kalos.backend.service.admin.gateway;

import java.math.BigDecimal;
import java.util.Map;

public interface CryptoBalanceGateway {
    /** Réseau KALOS (USDT_TRC20, USDT_BEP20) -> solde disponible. Lève ExternalProviderException si le fournisseur est indisponible. */
    Map<String, BigDecimal> availableBalances();
}
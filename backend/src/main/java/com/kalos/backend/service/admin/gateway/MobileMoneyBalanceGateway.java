package com.kalos.backend.service.admin.gateway;

import java.math.BigDecimal;

public interface MobileMoneyBalanceGateway {
    /** Solde FCFA disponible du compte de déboursement. Lève ExternalProviderException si indisponible ou illisible. */
    BigDecimal availableBalanceXof();
}
package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.ProviderBalancesResponse;

public interface AdminProviderMonitoringService {

    /** Soldes, engagements et alertes. Ne lève jamais d'exception fournisseur : un fournisseur indisponible donne UNAVAILABLE. */
    ProviderBalancesResponse balances();
}
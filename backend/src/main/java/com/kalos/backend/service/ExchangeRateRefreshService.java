package com.kalos.backend.service;

import com.kalos.backend.enums.ExchangeRateFetchStatus;

public interface ExchangeRateRefreshService {

    /**
     * Récupère le taux USD/XOF chez Frankfurter et l'active comme taux USDT/XOF (hypothèse
     * métier : 1 USDT ≈ 1 USD). Ne lève jamais d'exception : tout échec est journalisé
     * (ExchangeRateFetchLog) et le taux actif reste inchangé.
     */
    ExchangeRateFetchStatus refreshUsdtXofRate();
}
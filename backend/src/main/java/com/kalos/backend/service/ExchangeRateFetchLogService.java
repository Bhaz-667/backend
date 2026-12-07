package com.kalos.backend.service;

import com.kalos.backend.entity.ExchangeRateFetchLog;

public interface ExchangeRateFetchLogService {

    /** Enregistre une tentative de synchronisation dans sa propre transaction, committée immédiatement. */
    ExchangeRateFetchLog record(ExchangeRateFetchLog entry);
}
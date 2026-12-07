package com.kalos.backend.service.impl;

import com.kalos.backend.entity.ExchangeRateFetchLog;
import com.kalos.backend.repository.ExchangeRateFetchLogRepository;
import com.kalos.backend.service.ExchangeRateFetchLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * REQUIRES_NEW : même principe que WebhookLogService. Une tentative en échec doit rester
 * tracée même si la transaction de mise à jour du taux est annulée.
 */
@Service
@RequiredArgsConstructor
public class ExchangeRateFetchLogServiceImpl implements ExchangeRateFetchLogService {

    private final ExchangeRateFetchLogRepository exchangeRateFetchLogRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public ExchangeRateFetchLog record(ExchangeRateFetchLog entry) {
        return exchangeRateFetchLogRepository.save(entry);
    }
}
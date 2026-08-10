package com.kalos.backend.service.impl;


import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.exception.ExchangeRateUnavailableException;
import com.kalos.backend.repository.ExchangeRateRepository;
import com.kalos.backend.service.ExchangeRateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;

    @Override
    @Transactional(readOnly = true)
    public ExchangeRate getActiveRate(String baseCurrency, String quoteCurrency) {
        return exchangeRateRepository
                .findFirstByBaseCurrencyAndQuoteCurrencyAndIsActiveTrueOrderByEffectiveFromDesc(baseCurrency, quoteCurrency)
                .orElseThrow(() -> new ExchangeRateUnavailableException(baseCurrency, quoteCurrency));
    }
}
package com.kalos.backend.service.impl;

import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.exception.ExchangeRateStaleException;
import com.kalos.backend.exception.ExchangeRateUnavailableException;
import com.kalos.backend.repository.ExchangeRateRepository;
import com.kalos.backend.service.ExchangeRateService;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.util.SystemConfigKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Porte d'entrée unique du taux actif pour les devis et les initiations. Un taux plus ancien
 * que EXCHANGE_RATE_MAX_AGE_DAYS est refusé : aucun nouveau devis n'est émis sur une donnée périmée.
 *
 * Cette garde ne concerne que les NOUVEAUX devis/initiations. Les transactions déjà créées
 * gardent leur taux figé (exchangeRateApplied) et le webhook/réconciliation ne lit jamais ce service.
 */
@Service
@RequiredArgsConstructor
public class ExchangeRateServiceImpl implements ExchangeRateService {

    private final ExchangeRateRepository exchangeRateRepository;
    private final SystemConfigService systemConfigService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public ExchangeRate getActiveRate(String baseCurrency, String quoteCurrency) {
        ExchangeRate rate = exchangeRateRepository
                .findFirstByBaseCurrencyAndQuoteCurrencyAndIsActiveTrueOrderByEffectiveFromDesc(baseCurrency, quoteCurrency)
                .orElseThrow(() -> new ExchangeRateUnavailableException(baseCurrency, quoteCurrency));

        assertFresh(rate);
        return rate;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> findActiveRateFetchedAt() {
        return exchangeRateRepository
                .findFirstByBaseCurrencyAndQuoteCurrencyAndIsActiveTrueOrderByEffectiveFromDesc("USDT", "XOF")
                .map(ExchangeRate::getEffectiveFrom);
    }

    private void assertFresh(ExchangeRate rate) {
        int maxAgeDays = systemConfigService.getInt(SystemConfigKeys.EXCHANGE_RATE_MAX_AGE_DAYS);
        long ageDays = ChronoUnit.DAYS.between(rate.getRateDate(), LocalDate.now(clock));

        if (ageDays > maxAgeDays) {
            throw new ExchangeRateStaleException(rate.getBaseCurrency(), rate.getQuoteCurrency(), ageDays, maxAgeDays);
        }
    }
}
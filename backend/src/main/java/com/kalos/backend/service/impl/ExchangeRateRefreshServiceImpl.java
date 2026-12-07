package com.kalos.backend.service.impl;

import com.kalos.backend.client.frankfurter.FrankfurterRateClient;
import com.kalos.backend.client.frankfurter.dto.FrankfurterRateResponse;
import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.entity.ExchangeRateFetchLog;
import com.kalos.backend.enums.ExchangeRateFetchStatus;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.repository.ExchangeRateRepository;
import com.kalos.backend.service.ExchangeRateFetchLogService;
import com.kalos.backend.service.ExchangeRateRefreshService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * HYPOTHÈSE MÉTIER ASSUMÉE : 1 USDT ≈ 1 USD. Le taux USD/XOF de Frankfurter (référence BCE)
 * est enregistré tel quel comme taux USDT/XOF. Elle ignore tout écart de cours de l'USDT par
 * rapport au dollar.
 *
 * L'appel HTTP se fait HORS transaction (aucune connexion base tenue pendant un appel réseau) ;
 * seule l'activation du taux passe par une transaction courte (TransactionTemplate).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExchangeRateRefreshServiceImpl implements ExchangeRateRefreshService {

    private static final String PROVIDER = "FRANKFURTER";
    private static final String PROVIDER_BASE = "USD";
    private static final String PROVIDER_QUOTE = "XOF";
    private static final String INTERNAL_BASE = "USDT";
    private static final String INTERNAL_QUOTE = "XOF";
    private static final int RATE_SCALE = 6;
    private static final int MAX_ERROR_MESSAGE_LENGTH = 1000;

    private final FrankfurterRateClient frankfurterRateClient;
    private final ExchangeRateRepository exchangeRateRepository;
    private final ExchangeRateFetchLogService exchangeRateFetchLogService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public ExchangeRateFetchStatus refreshUsdtXofRate() {
        Instant attemptedAt = clock.instant();
        long startNanos = System.nanoTime();

        try {
            FrankfurterRateResponse response = frankfurterRateClient.fetchRate(PROVIDER_BASE, PROVIDER_QUOTE);
            validate(response);

            // Même échelle que la colonne NUMERIC(19,6) : la comparaison avec le taux déjà stocké reste exacte.
            BigDecimal rate = response.rate().setScale(RATE_SCALE, RoundingMode.HALF_UP);

            boolean activated = Boolean.TRUE.equals(
                    transactionTemplate.execute(status -> activateIfNew(rate, response.date(), attemptedAt)));

            ExchangeRateFetchStatus result = activated
                    ? ExchangeRateFetchStatus.SUCCESS
                    : ExchangeRateFetchStatus.UNCHANGED;

            recordAttempt(result, rate, response.date(), null, startNanos, attemptedAt);

            if (activated) {
                log.info("Taux {}/{} mis à jour : {} (publié le {}, source {})",
                        INTERNAL_BASE, INTERNAL_QUOTE, rate, response.date(), PROVIDER);
            } else {
                log.debug("Taux {}/{} inchangé : {} (publié le {})",
                        INTERNAL_BASE, INTERNAL_QUOTE, rate, response.date());
            }
            return result;

        } catch (Exception ex) {
            log.error("Échec de la synchronisation du taux {}/{} : le taux actif reste inchangé",
                    INTERNAL_BASE, INTERNAL_QUOTE, ex);
            recordAttempt(ExchangeRateFetchStatus.FAILURE, null, null, truncate(ex.getMessage()), startNanos, attemptedAt);
            return ExchangeRateFetchStatus.FAILURE;
        }
    }

    private void validate(FrankfurterRateResponse response) {
        if (response.rate() == null || response.rate().signum() <= 0) {
            throw new ExternalProviderException("Frankfurter", "Taux absent ou non positif dans la réponse");
        }
        if (response.date() == null) {
            throw new ExternalProviderException("Frankfurter", "Date de publication absente de la réponse");
        }
        if (!PROVIDER_BASE.equalsIgnoreCase(response.base()) || !PROVIDER_QUOTE.equalsIgnoreCase(response.quote())) {
            throw new ExternalProviderException("Frankfurter",
                    "Paire inattendue dans la réponse : " + response.base() + "/" + response.quote());
        }
        // Une date future fausserait le calcul d'âge (âge négatif, donc jamais périmé).
        if (response.date().isAfter(LocalDate.now(clock).plusDays(1))) {
            throw new ExternalProviderException("Frankfurter",
                    "Date de publication dans le futur : " + response.date());
        }
    }

    /** @return true si un nouveau taux a été activé, false si le taux actif est déjà identique. */
    private boolean activateIfNew(BigDecimal rate, LocalDate rateDate, Instant now) {
        Optional<ExchangeRate> active = exchangeRateRepository
                .findFirstByBaseCurrencyAndQuoteCurrencyAndIsActiveTrueOrderByEffectiveFromDesc(INTERNAL_BASE, INTERNAL_QUOTE);

        if (active.isPresent()) {
            ExchangeRate current = active.get();
            boolean identical = PROVIDER.equals(current.getSource())
                    && rateDate.equals(current.getRateDate())
                    && rate.compareTo(current.getRate()) == 0;
            if (identical) {
                return false;
            }
        }

        // Désactivation puis insertion dans la même transaction : l'index unique partiel
        // (un seul taux actif par paire) n'est jamais violé.
        exchangeRateRepository.deactivateCurrentActiveRate(INTERNAL_BASE, INTERNAL_QUOTE, now);
        exchangeRateRepository.save(ExchangeRate.builder()
                .baseCurrency(INTERNAL_BASE)
                .quoteCurrency(INTERNAL_QUOTE)
                .rate(rate)
                .source(PROVIDER)
                .rateDate(rateDate)
                .effectiveFrom(now)
                .isActive(true)
                .build());
        return true;
    }

    private void recordAttempt(
            ExchangeRateFetchStatus status,
            BigDecimal rate,
            LocalDate rateDate,
            String errorMessage,
            long startNanos,
            Instant attemptedAt
    ) {
        exchangeRateFetchLogService.record(ExchangeRateFetchLog.builder()
                .provider(PROVIDER)
                .baseCurrency(PROVIDER_BASE)
                .quoteCurrency(PROVIDER_QUOTE)
                .status(status)
                .fetchedRate(rate)
                .rateDate(rateDate)
                .errorMessage(errorMessage)
                .durationMs((System.nanoTime() - startNanos) / 1_000_000)
                .attemptedAt(attemptedAt)
                .build());
    }

    private String truncate(String message) {
        if (message == null) {
            return null;
        }
        return message.length() <= MAX_ERROR_MESSAGE_LENGTH ? message : message.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }
}
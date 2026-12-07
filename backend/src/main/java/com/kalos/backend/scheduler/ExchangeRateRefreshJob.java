package com.kalos.backend.scheduler;

import com.kalos.backend.service.ExchangeRateRefreshService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Synchronisation quotidienne du taux (cron configurable, UTC) + synchronisation au démarrage.
 * Orchestrateur pur : toute la logique et la journalisation sont dans ExchangeRateRefreshService,
 * qui ne lève jamais d'exception.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ExchangeRateRefreshJob {

    private final ExchangeRateRefreshService exchangeRateRefreshService;

    @Value("${kalos.scheduler.exchange-rate-refresh.refresh-on-startup:true}")
    private boolean refreshOnStartup;

    @Scheduled(cron = "${kalos.scheduler.exchange-rate-refresh.cron:0 30 17 * * *}", zone = "UTC")
    public void refreshDaily() {
        exchangeRateRefreshService.refreshUsdtXofRate();
    }

    @EventListener(ApplicationReadyEvent.class)
    public void refreshOnStartup() {
        if (!refreshOnStartup) {
            return;
        }
        log.info("Synchronisation du taux de change au démarrage");
        exchangeRateRefreshService.refreshUsdtXofRate();
    }
}
package com.kalos.backend.scheduler;

import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.MobileMoneyCollectionProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Filet de sécurité du Flux 2 : callbacks / IPN perdus, expiration des collectes, retraits restés en cours. */
@Component
@RequiredArgsConstructor
@Slf4j
public class Flow2ReconciliationJob {

    private final MobileMoneyCollectionProcessingService collectionProcessingService;
    private final CryptoPayoutService cryptoPayoutService;

    @Scheduled(fixedDelayString = "${kalos.scheduler.flow2-reconciliation.fixed-delay-ms:60000}")
    public void run() {
        try {
            int expired = collectionProcessingService.reconcilePendingAndExpire();
            if (expired > 0) {
                log.info("Flux 2 : {} collecte(s) expirée(s)", expired);
            }
        } catch (RuntimeException ex) {
            log.error("Flux 2 : échec de la réconciliation des collectes", ex);
        }
        try {
            cryptoPayoutService.reconcileStaleCryptoPayouts();
        } catch (RuntimeException ex) {
            log.error("Flux 2 : échec de la réconciliation des retraits", ex);
        }
    }
}
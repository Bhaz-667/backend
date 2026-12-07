package com.kalos.backend.scheduler;

import com.kalos.backend.service.TransactionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Fait expirer les transactions AWAITING_DEPOSIT dont la date limite de dépôt est dépassée.
 * Volontairement limité à ce seul statut : une transaction déjà en DEPOSIT_DETECTED a vu
 * passer un dépôt on-chain (même non encore confirmé) et ne doit jamais expirer — c'est au
 * job de réconciliation, pas à celui-ci, de traiter d'éventuels blocages plus en aval.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionExpirationJob {

    private final TransactionService transactionService;

    @Scheduled(fixedDelayString = "${kalos.scheduler.transaction-expiration.fixed-delay-ms:60000}")
    public void expireStaleTransactions() {
        int expiredCount = transactionService.expireStaleAwaitingDepositTransactions();
        if (expiredCount > 0) {
            log.info("Job d'expiration : {} transaction(s) passée(s) en EXPIRED", expiredCount);
        }
    }
}
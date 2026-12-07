package com.kalos.backend.scheduler;

import com.kalos.backend.service.IdempotenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Purge les clés d'idempotence expirées, pour éviter une croissance non bornée de la table
 * idempotency_keys. Journalisation déjà assurée dans IdempotenceService.purgeExpiredKeys().
 */
@Component
@RequiredArgsConstructor
public class IdempotencyKeyPurgeJob {

    private final IdempotenceService idempotenceService;

    @Scheduled(fixedDelayString = "${kalos.scheduler.idempotency-purge.fixed-delay-ms:3600000}")
    public void purgeExpiredKeys() {
        idempotenceService.purgeExpiredKeys();
    }
}
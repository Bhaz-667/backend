package com.kalos.backend.job;

import com.kalos.backend.config.AdminSecurityProperties;
import com.kalos.backend.repository.AdminRefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

/**
 * Supprime les refresh tokens expirés depuis plus de la durée de rétention. Idempotent : une exécution simultanée sur
 * plusieurs instances est sans danger. Le cron est surchargeable via kalos.admin.refresh-token-cleanup-cron.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminRefreshTokenCleanupJob {

    private final AdminRefreshTokenRepository refreshTokenRepository;
    private final AdminSecurityProperties properties;
    private final Clock clock;

    @Scheduled(cron = "${kalos.admin.refresh-token-cleanup-cron:0 30 3 * * *}", zone = "UTC")
    @Transactional
    public void purgeExpiredTokens() {
        Instant threshold = Instant.now(clock).minus(properties.getRefreshTokenRetention());
        int deleted = refreshTokenRepository.deleteExpiredBefore(threshold);
        if (deleted > 0) {
            log.info("Purge des refresh tokens admin : {} supprimé(s) (expirés avant {})", deleted, threshold);
        }
    }
}
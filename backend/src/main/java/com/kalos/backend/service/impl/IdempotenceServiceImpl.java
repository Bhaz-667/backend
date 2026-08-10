package com.kalos.backend.service.impl;

import com.kalos.backend.entity.IdempotencyKey;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.IdempotencyStatus;
import com.kalos.backend.repository.IdempotencyKeyRepository;
import com.kalos.backend.service.IdempotenceService;
import com.kalos.backend.service.IdempotencyCheckResult;
import com.kalos.backend.service.SystemConfigService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Implémentation critique pour un système account-less : c'est la seule protection
 * contre les doubles transactions en l'absence de session utilisateur.
 *
 * Point d'architecture important : checkAndLock, markCompleted et markFailed s'exécutent
 * chacune dans leur PROPRE transaction courte (REQUIRES_NEW), commitée immédiatement.
 * On n'utilise pas un verrou pessimiste tenu pendant toute la durée du traitement métier
 * (qui inclut potentiellement des appels réseau externes lents) : cela bloquerait
 * inutilement la base. À la place, le statut IN_PROGRESS, une fois committé, sert de
 * marqueur visible immédiatement par toute requête concurrente.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotenceServiceImpl implements IdempotenceService {

    private static final String HASH_ALGORITHM = "SHA-256";

    private final IdempotencyKeyRepository idempotencyKeyRepository;
    private final SystemConfigService systemConfigService;

    @Override
    public String hashPayload(String requestPayload) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            byte[] hashBytes = digest.digest(requestPayload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashBytes);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Algorithme de hachage indisponible : " + HASH_ALGORITHM, e);
        }
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IdempotencyCheckResult checkAndLock(String keyValue, String requestHash) {
        Optional<IdempotencyKey> existingOpt = idempotencyKeyRepository.findByKeyValueForUpdate(keyValue);

        if (existingOpt.isPresent()) {
            IdempotencyKey existing = existingOpt.get();

            if (existing.getExpiresAt().isBefore(Instant.now())) {
                idempotencyKeyRepository.delete(existing);
            } else if (!existing.getRequestHash().equals(requestHash)) {
                return new IdempotencyCheckResult.PayloadConflict();
            } else if (existing.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                return new IdempotencyCheckResult.ConcurrentRequestInProgress();
            } else if (existing.getStatus() == IdempotencyStatus.COMPLETED) {
                return new IdempotencyCheckResult.Replay(
                        existing.getResponseStatusCode() != null ? existing.getResponseStatusCode() : 200,
                        existing.getResponseBody()
                );
            } else {
                // FAILED : on libère la clé pour autoriser une nouvelle tentative légitime.
                idempotencyKeyRepository.delete(existing);
            }
        }

        int ttlHours = systemConfigService.getIdempotencyKeyTtlHours();
        IdempotencyKey newKey = IdempotencyKey.builder()
                .keyValue(keyValue)
                .requestHash(requestHash)
                .status(IdempotencyStatus.IN_PROGRESS)
                .expiresAt(Instant.now().plus(ttlHours, ChronoUnit.HOURS))
                .build();
        idempotencyKeyRepository.save(newKey);

        return new IdempotencyCheckResult.Proceed(keyValue);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markCompleted(String keyValue, int responseStatusCode, String responseBody, Transaction transaction) {
        idempotencyKeyRepository.findByKeyValueForUpdate(keyValue).ifPresentOrElse(key -> {
            key.setStatus(IdempotencyStatus.COMPLETED);
            key.setResponseStatusCode(responseStatusCode);
            key.setResponseBody(responseBody);
            key.setTransaction(transaction);
            idempotencyKeyRepository.save(key);
        }, () -> log.warn("Finalisation ignorée : clé d'idempotence introuvable ({})", keyValue));
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void markFailed(String keyValue) {
        idempotencyKeyRepository.findByKeyValueForUpdate(keyValue)
                .ifPresent(key -> {
                    key.setStatus(IdempotencyStatus.FAILED);
                    idempotencyKeyRepository.save(key);
                });
    }
}
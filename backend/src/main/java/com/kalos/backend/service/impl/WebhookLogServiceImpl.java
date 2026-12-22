package com.kalos.backend.service.impl;

import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.WebhookSource;
import com.kalos.backend.enums.WebhookStatus;
import com.kalos.backend.repository.PaymentWebhookLogRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.WebhookLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * L'enregistrement initial s'exécute dans sa PROPRE transaction (REQUIRES_NEW), committée
 * immédiatement : même si le traitement métier qui suit échoue ou lève une exception,
 * la preuve brute de la notification reste conservée pour l'audit. C'est le même principe
 * que celui déjà appliqué à IdempotenceService (Étape 4).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class WebhookLogServiceImpl implements WebhookLogService {

    private final PaymentWebhookLogRepository paymentWebhookLogRepository;
    private final TransactionRepository transactionRepository;

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public PaymentWebhookLog recordIncomingWebhook(
            WebhookSource source,
            String eventType,
            String rawPayload,
            String httpHeadersJson,
            String originIpAddress,
            boolean signatureValid
    ) {
        PaymentWebhookLog logEntry = PaymentWebhookLog.builder()
                .source(source)
                .eventType(eventType)
                .rawPayload(rawPayload)
                .httpHeaders(httpHeadersJson)
                .originIpAddress(originIpAddress)
                .signatureValid(signatureValid)
                .status(signatureValid ? WebhookStatus.RECEIVED : WebhookStatus.SIGNATURE_INVALID)
                .receivedAt(Instant.now())
                .build();

        PaymentWebhookLog saved = paymentWebhookLogRepository.save(logEntry);
        if (!signatureValid) {
            log.warn("Webhook {} reçu avec une signature invalide (log {})", source, saved.getId());
        }
        return saved;
    }

    @Override
    @Transactional
    public void attachTransaction(UUID logId, Transaction transaction) {
        paymentWebhookLogRepository.findById(logId).ifPresent(logEntry -> {
            Transaction managedRef = (transaction != null && transaction.getId() != null)
                    ? transactionRepository.getReferenceById(transaction.getId())
                    : null;
            logEntry.setTransaction(managedRef);
            paymentWebhookLogRepository.save(logEntry);
        });
    }

    @Override
    @Transactional
    public void markProcessed(UUID logId) {
        updateStatus(logId, WebhookStatus.PROCESSED, null);
    }

    @Override
    @Transactional
    public void markIgnoredDuplicate(UUID logId) {
        updateStatus(logId, WebhookStatus.IGNORED_DUPLICATE, null);
    }

    @Override
    @Transactional
    public void markProcessingFailed(UUID logId, String errorMessage) {
        updateStatus(logId, WebhookStatus.PROCESSING_FAILED, errorMessage);
    }

    private void updateStatus(UUID logId, WebhookStatus status, String errorMessage) {
        paymentWebhookLogRepository.findById(logId).ifPresent(logEntry -> {
            logEntry.setStatus(status);
            logEntry.setProcessingError(errorMessage);
            logEntry.setProcessedAt(Instant.now());
            paymentWebhookLogRepository.save(logEntry);
        });
    }
}
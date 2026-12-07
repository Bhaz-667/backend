package com.kalos.backend.scheduler;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.TransactionWebhookProcessingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Détecte les transactions bloquées en PAYMENT_PROCESSING depuis plus longtemps que le seuil
 * configuré (callback PayDunya jamais reçu ou perdu en route) et délègue le rattrapage à
 * TransactionWebhookProcessingService.reconcilePaymentProcessing, transaction par transaction.
 *
 * Chaque élément est traité dans sa propre transaction courte (portée par le service appelé) :
 * un échec isolé sur une transaction (ex: erreur réseau PayDunya) ne doit jamais empêcher le
 * traitement des autres candidates de ce passage.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentProcessingReconciliationJob {

    private final TransactionRepository transactionRepository;
    private final TransactionWebhookProcessingService transactionWebhookProcessingService;
    private final SystemConfigService systemConfigService;

    @Scheduled(fixedDelayString = "${kalos.scheduler.payment-processing-reconciliation.fixed-delay-ms:120000}")
    public void reconcileStuckPayments() {
        int thresholdMinutes = systemConfigService.getPaymentProcessingReconciliationThresholdMinutes();
        Instant threshold = Instant.now().minus(thresholdMinutes, ChronoUnit.MINUTES);

        List<Transaction> staleTransactions = transactionRepository
                .findByStatusAndUpdatedAtBefore(TransactionStatus.PAYMENT_PROCESSING, threshold);

        if (staleTransactions.isEmpty()) {
            return;
        }

        log.info("Réconciliation : {} transaction(s) en PAYMENT_PROCESSING depuis plus de {} minutes à vérifier",
                staleTransactions.size(), thresholdMinutes);

        for (Transaction transaction : staleTransactions) {
            try {
                transactionWebhookProcessingService.reconcilePaymentProcessing(transaction.getReference());
            } catch (Exception ex) {
                log.error("Échec de la réconciliation pour la transaction {} — nouvelle tentative au prochain passage",
                        transaction.getReference(), ex);
            }
        }
    }
}
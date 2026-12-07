package com.kalos.backend.service.impl;

import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.PayoutAggregator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.CryptoWithdrawalRejectedException;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.CryptoWithdrawalService;
import com.kalos.backend.service.CryptoWithdrawalService.WithdrawalInfo;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.WebhookLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Règle d'or : create_withdrawal n'est PAS idempotent. Un second appel peut envoyer les fonds deux fois.
 *  - marqueur crypto_payout_attempted_at posé (et commité) AVANT l'appel ;
 *  - erreur « claire » du fournisseur  => rien n'est parti : marqueur effacé, nouvel essai possible ;
 *  - timeout / réponse illisible       => AMBIGU : marqueur conservé, jamais de retry ni de remboursement automatique,
 *                                         la transaction attend une revue manuelle (MANUAL_REVIEW dans les logs).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CryptoPayoutServiceImpl implements CryptoPayoutService {

    private final TransactionRepository transactionRepository;
    private final CryptoWithdrawalService withdrawalService;
    private final Flow2SettlementSupport settlement;
    private final SystemConfigService systemConfigService;
    private final WebhookLogService webhookLogService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    private record PayoutPlan(String reference, CryptoNetworkCode network, BigDecimal netUsdt, String address) {
    }

    @Override
    public void executePayout(String reference) {
        PayoutPlan plan = transactionTemplate.execute(status -> reserveAttempt(reference));
        if (plan == null) {
            return;
        }

        String withdrawalId;
        try {
            withdrawalId = withdrawalService.createWithdrawal(plan.reference(), plan.network(), plan.netUsdt(), plan.address());
        } catch (CryptoWithdrawalRejectedException ex) {
            // Aucun retrait créé (certain) : on libère le marqueur, la réconciliation réessaiera jusqu'au seuil dur.
            log.error("Retrait refusé pour {} (aucun fonds envoyé) : {}", reference, ex.getMessage());
            transactionTemplate.executeWithoutResult(status -> clearAttempt(reference));
            return;
        } catch (ExternalProviderException ex) {
            log.error("MANUAL_REVIEW : résultat AMBIGU du retrait pour {} ({}). Vérifier dans CoinPayments "
                    + "(note = référence) AVANT toute action. Aucun nouvel envoi automatique.", reference, ex.getMessage());
            return;
        }

        transactionTemplate.executeWithoutResult(status -> storeWithdrawalId(reference, withdrawalId));
    }

    private PayoutPlan reserveAttempt(String reference) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getDirection() != TransactionDirection.MOBILE_MONEY_TO_CRYPTO
                || t.getStatus() != TransactionStatus.CRYPTO_PAYOUT_PROCESSING) {
            return null;
        }
        if (t.getPayoutProviderReference() != null && !t.getPayoutProviderReference().isBlank()) {
            return null; // retrait déjà créé
        }
        if (t.getCryptoPayoutAttemptedAt() != null) {
            log.error("MANUAL_REVIEW : une tentative de retrait a déjà eu lieu pour {} sans identifiant enregistré.", reference);
            return null;
        }
        t.setCryptoPayoutAttemptedAt(Instant.now(clock));
        transactionRepository.save(t);
        return new PayoutPlan(t.getReference(), t.getCryptoNetwork().getNetworkCode(), t.getNetPayoutUsdt(), t.getReceptionAddress());
    }

    private void clearAttempt(String reference) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t != null && t.getStatus() == TransactionStatus.CRYPTO_PAYOUT_PROCESSING
                && (t.getPayoutProviderReference() == null || t.getPayoutProviderReference().isBlank())) {
            t.setCryptoPayoutAttemptedAt(null);
            transactionRepository.save(t);
        }
    }

    private void storeWithdrawalId(String reference, String withdrawalId) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getStatus() != TransactionStatus.CRYPTO_PAYOUT_PROCESSING) {
            log.error("CRITIQUE : retrait {} créé pour {} mais la transaction n'est plus en CRYPTO_PAYOUT_PROCESSING. Vérification manuelle.",
                    withdrawalId, reference);
            return;
        }
        t.setPayoutAggregator(PayoutAggregator.COINPAYMENTS);
        t.setPayoutProviderReference(withdrawalId);
        transactionRepository.save(t);
        log.info("Retrait USDT {} créé pour {}", withdrawalId, reference);
    }

    @Override
    public void handleWithdrawalIpn(String withdrawalId, PaymentWebhookLog logEntry) {
        if (withdrawalId == null || withdrawalId.isBlank()) {
            webhookLogService.markProcessingFailed(logEntry.getId(), "Champ 'id' absent de l'IPN de retrait");
            return;
        }
        Transaction t = transactionRepository.findByPayoutProviderReference(withdrawalId).orElse(null);
        if (t == null || t.getDirection() != TransactionDirection.MOBILE_MONEY_TO_CRYPTO) {
            // L'IPN peut précéder l'enregistrement de l'identifiant : la réconciliation périodique tranchera.
            webhookLogService.markProcessingFailed(logEntry.getId(),
                    "Identifiant de retrait inconnu (peut précéder son enregistrement) : réconciliation périodique");
            return;
        }
        webhookLogService.attachTransaction(logEntry.getId(), t);
        reconcileCryptoPayout(t.getReference());
        webhookLogService.markProcessed(logEntry.getId());
    }

    @Override
    public void reconcileCryptoPayout(String reference) {
        Transaction snapshot = transactionRepository.findByReference(reference).orElse(null);
        if (snapshot == null || snapshot.getStatus() != TransactionStatus.CRYPTO_PAYOUT_PROCESSING) {
            return;
        }

        String withdrawalId = snapshot.getPayoutProviderReference();
        if (withdrawalId == null || withdrawalId.isBlank()) {
            reconcileWithoutWithdrawalId(snapshot);
            return;
        }

        WithdrawalInfo info = withdrawalService.getWithdrawalInfo(withdrawalId);
        transactionTemplate.executeWithoutResult(status -> applyWithdrawalInfo(reference, info));
    }

    /** Sans identifiant : soit rien n'a été tenté (on réessaie, puis on rembourse au seuil dur), soit l'état est ambigu (revue manuelle). */
    private void reconcileWithoutWithdrawalId(Transaction snapshot) {
        if (snapshot.getCryptoPayoutAttemptedAt() != null) {
            log.error("MANUAL_REVIEW : retrait ambigu pour {} (tentative sans identifiant). Aucun retry ni remboursement automatique.",
                    snapshot.getReference());
            return;
        }
        if (minutesSincePayoutRequested(snapshot) >= systemConfigService.getPaymentProcessingHardFailureThresholdMinutes()) {
            transactionTemplate.executeWithoutResult(status -> {
                Transaction t = transactionRepository.findByReferenceForUpdate(snapshot.getReference()).orElse(null);
                if (t != null && t.getStatus() == TransactionStatus.CRYPTO_PAYOUT_PROCESSING
                        && t.getCryptoPayoutAttemptedAt() == null
                        && (t.getPayoutProviderReference() == null || t.getPayoutProviderReference().isBlank())) {
                    settlement.refundCollected(t, "Retrait USDT impossible dans le délai imparti (aucun fonds crypto envoyé)");
                }
            });
        } else {
            executePayout(snapshot.getReference());
        }
    }

    private void applyWithdrawalInfo(String reference, WithdrawalInfo info) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getStatus() != TransactionStatus.CRYPTO_PAYOUT_PROCESSING) {
            return;
        }
        switch (info.status()) {
            case COMPLETED -> {
                settlement.completePayout(t, info.txHash());
                log.info("Transaction {} COMPLETED (retrait USDT confirmé)", reference);
            }
            case CANCELLED -> settlement.refundCollected(t, "Retrait USDT annulé chez le fournisseur (aucun fonds crypto envoyé)");
            case AWAITING_CONFIRMATION -> log.error(
                    "MANUAL_REVIEW : retrait de {} en attente de confirmation e-mail (auto_confirm aurait dû l'éviter)", reference);
            default -> {
                // PENDING / UNKNOWN : jamais de remboursement automatique, les fonds peuvent encore partir.
                long minutes = minutesSincePayoutRequested(t);
                if (minutes >= systemConfigService.getPaymentProcessingHardFailureThresholdMinutes()) {
                    log.error("MANUAL_REVIEW : retrait de {} en statut {} depuis {} min. Vérifier dans CoinPayments.",
                            reference, info.status(), minutes);
                }
            }
        }
    }

    @Override
    public int reconcileStaleCryptoPayouts() {
        Instant threshold = Instant.now(clock)
                .minus(Duration.ofMinutes(systemConfigService.getPaymentProcessingReconciliationThresholdMinutes()));
        List<Transaction> stale = transactionRepository
                .findByStatusAndUpdatedAtBefore(TransactionStatus.CRYPTO_PAYOUT_PROCESSING, threshold);
        for (Transaction t : stale) {
            try {
                reconcileCryptoPayout(t.getReference());
            } catch (RuntimeException ex) {
                log.error("Réconciliation du retrait pour {} en erreur", t.getReference(), ex);
            }
        }
        return stale.size();
    }

    private long minutesSincePayoutRequested(Transaction t) {
        Instant since = t.getPayoutRequestedAt() != null ? t.getPayoutRequestedAt() : t.getUpdatedAt();
        return Duration.between(since, Instant.now(clock)).toMinutes();
    }
}
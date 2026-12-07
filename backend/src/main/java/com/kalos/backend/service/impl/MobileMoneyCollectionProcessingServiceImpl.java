package com.kalos.backend.service.impl;

import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.CollectionStatus;
import com.kalos.backend.service.CollectionStatusResult;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.MobileMoneyCollectionProcessingService;
import com.kalos.backend.service.MobileMoneyCollectionService;
import com.kalos.backend.service.WebhookLogService;
import com.kalos.backend.util.FormBodyParser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Non transactionnel au niveau de la classe : relecture HTTP hors verrou, application du résultat sous verrou pessimiste. */
@Service
@RequiredArgsConstructor
@Slf4j
public class MobileMoneyCollectionProcessingServiceImpl implements MobileMoneyCollectionProcessingService {

    /** Âge minimal (secondes) avant relecture périodique : laisse le callback arriver en premier. */
    private static final long POLL_MIN_AGE_SECONDS = 60;

    private final TransactionRepository transactionRepository;
    private final MobileMoneyCollectionService collectionService;
    private final CryptoPayoutService cryptoPayoutService;
    private final Flow2SettlementSupport settlement;
    private final WebhookLogService webhookLogService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    @Override
    public Optional<String> processCollectCallback(String rawBody, PaymentWebhookLog logEntry) {
        Map<String, String> params = FormBodyParser.parse(rawBody);
        String token = params.get("data[invoice][token]");
        if (token == null || token.isBlank()) {
            webhookLogService.markProcessingFailed(logEntry.getId(), "Jeton de facture absent du callback de collecte");
            return Optional.empty();
        }

        Transaction t = transactionRepository.findByCollectToken(token).orElse(null);
        if (t == null || t.getDirection() != TransactionDirection.MOBILE_MONEY_TO_CRYPTO) {
            log.warn("Callback de collecte pour un jeton inconnu");
            webhookLogService.markIgnoredDuplicate(logEntry.getId());
            return Optional.empty();
        }
        webhookLogService.attachTransaction(logEntry.getId(), t);

        // Le contenu du callback n'est JAMAIS cru : il déclenche une relecture authentifiée du statut.
        Optional<String> payoutReference = reconcileCollection(t.getReference());
        webhookLogService.markProcessed(logEntry.getId());
        return payoutReference;
    }

    @Override
    public Optional<String> reconcileCollection(String reference) {
        Transaction snapshot = transactionRepository.findByReference(reference).orElse(null);
        if (snapshot == null || snapshot.getDirection() != TransactionDirection.MOBILE_MONEY_TO_CRYPTO
                || snapshot.getCollectToken() == null || snapshot.getCollectToken().isBlank()) {
            return Optional.empty();
        }
        CollectionStatusResult result = collectionService.queryCollection(snapshot.getCollectToken());
        return transactionTemplate.execute(status -> applyCollectionStatus(reference, result));
    }

    private Optional<String> applyCollectionStatus(String reference, CollectionStatusResult result) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getDirection() != TransactionDirection.MOBILE_MONEY_TO_CRYPTO) {
            return Optional.empty();
        }
        TransactionStatus s = t.getStatus();
        boolean active = s == TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT
                || s == TransactionStatus.MOBILE_MONEY_PAYMENT_DETECTED;
        boolean late = s == TransactionStatus.EXPIRED || s == TransactionStatus.CANCELLED || s == TransactionStatus.FAILED;

        if (result.status() == CollectionStatus.COMPLETED) {
            if (!active && !late) {
                return Optional.empty(); // déjà traité : doublon de callback
            }
            if (!matches(t, result)) {
                // Argent peut-être reçu mais montant ou référence incohérents : AUCUN envoi de crypto.
                log.error("MANUAL_REVIEW : collecte {} complétée mais incohérente (montant={}, référence={}, attendu={})",
                        reference, result.amountFcfa(), result.customReference(), t.getAmountFcfa());
                return Optional.empty();
            }
            if (active) {
                settlement.confirmCollection(t);
                settlement.startCryptoPayout(t);
                return Optional.of(reference);
            }
            settlement.refundLateCollection(t, "Paiement reçu après le délai (" + s + ") : remboursement à traiter");
            return Optional.empty();
        }

        if (result.status() == CollectionStatus.FAILED && active) {
            settlement.fail(t, "Paiement Mobile Money refusé ou annulé");
        }
        return Optional.empty(); // PENDING / UNKNOWN : on attendra le prochain passage
    }

    private boolean matches(Transaction t, CollectionStatusResult r) {
        boolean amountOk = r.amountFcfa() != null && r.amountFcfa().compareTo(t.getAmountFcfa()) == 0;
        boolean referenceOk = r.customReference() == null || r.customReference().equals(t.getReference());
        return amountOk && referenceOk;
    }

    @Override
    public int reconcilePendingAndExpire() {
        Instant now = Instant.now(clock);
        List<TransactionStatus> pendingStatuses = List.of(
                TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT, TransactionStatus.MOBILE_MONEY_PAYMENT_DETECTED);

        // 1. Relecture des collectes en attente (rattrape un callback perdu ou rejeté).
        List<Transaction> toPoll = new ArrayList<>();
        for (TransactionStatus st : pendingStatuses) {
            toPoll.addAll(transactionRepository.findByStatusAndUpdatedAtBefore(st, now.minusSeconds(POLL_MIN_AGE_SECONDS)));
        }
        for (Transaction t : toPoll) {
            reconcileAndTriggerPayout(t.getReference());
        }

        // 2. Expiration : dernière relecture, puis EXPIRED si le paiement n'a toujours pas abouti.
        int expired = 0;
        for (TransactionStatus st : pendingStatuses) {
            for (Transaction t : transactionRepository.findByStatusAndExpiresAtBefore(st, now)) {
                reconcileAndTriggerPayout(t.getReference());
                Boolean done = transactionTemplate.execute(status -> expireIfStillPending(t.getReference(), now));
                if (Boolean.TRUE.equals(done)) {
                    expired++;
                }
            }
        }
        return expired;
    }

    private void reconcileAndTriggerPayout(String reference) {
        try {
            reconcileCollection(reference).ifPresent(cryptoPayoutService::executePayout);
        } catch (RuntimeException ex) {
            log.error("Relecture de la collecte {} en erreur", reference, ex);
        }
    }

    private boolean expireIfStillPending(String reference, Instant now) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getExpiresAt() == null || !t.getExpiresAt().isBefore(now)) {
            return false;
        }
        if (t.getStatus() != TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT
                && t.getStatus() != TransactionStatus.MOBILE_MONEY_PAYMENT_DETECTED) {
            return false;
        }
        settlement.expire(t);
        log.info("Transaction {} expirée (paiement Mobile Money non finalisé)", reference);
        return true;
    }
}
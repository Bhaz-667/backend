package com.kalos.backend.service.impl;

import com.kalos.backend.config.CoinPaymentsProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.MobileMoneyPayoutService;
import com.kalos.backend.service.MobileMoneyPayoutStatusService;
import com.kalos.backend.service.PayoutExecutionService;
import com.kalos.backend.service.PayoutStatus;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.TransactionWebhookProcessingService;
import com.kalos.backend.service.WebhookLogService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Non transactionnel au niveau de la classe : les sections critiques utilisent un
 * TransactionTemplate court, et les appels HTTP / journaux de webhook se font hors verrou.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionWebhookProcessingServiceImpl implements TransactionWebhookProcessingService {

    private final TransactionRepository transactionRepository;
    private final WebhookLogService webhookLogService;
    private final MobileMoneyPayoutService mobileMoneyPayoutService;
    private final MobileMoneyPayoutStatusService mobileMoneyPayoutStatusService;
    private final PayoutExecutionService payoutExecutionService;
    private final CryptoPayoutService cryptoPayoutService;
    private final TransactionSettlementSupport settlement;
    private final SystemConfigService systemConfigService;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final CoinPaymentsProperties coinPaymentsProperties;

    // ------------------------------------------------------------------ résultats internes

    private enum Kind { PROCESSED, IGNORED, REVIEW }

    private record IpnResult(Kind kind, String message, String payoutReference) {
        static IpnResult processed() { return new IpnResult(Kind.PROCESSED, null, null); }
        static IpnResult processedWithPayout(String ref) { return new IpnResult(Kind.PROCESSED, null, ref); }
        static IpnResult ignored(String why) { return new IpnResult(Kind.IGNORED, why, null); }
        static IpnResult review(String why) { return new IpnResult(Kind.REVIEW, why, null); }
    }

    private enum Decision { DONE, RESUBMIT, WAIT }

    // ------------------------------------------------------------------ IPN CoinPayments

    @Override
    public Optional<String> processCoinPaymentsIpn(String rawBody, PaymentWebhookLog logEntry) {
        UUID logId = logEntry.getId();
        Map<String, String> params = parseFormUrlEncoded(rawBody);

        String ipnType = params.get("ipn_type");
        if ("withdrawal".equalsIgnoreCase(ipnType)) {
            cryptoPayoutService.handleWithdrawalIpn(params.get("id"), logEntry);
            return Optional.empty();
        }

        if (ipnType != null && !"deposit".equalsIgnoreCase(ipnType)) {
            webhookLogService.markIgnoredDuplicate(logId);
            return Optional.empty();
        }

        String address = params.get("address");
        if (address == null || address.isBlank()) {
            webhookLogService.markProcessingFailed(logId, "Champ 'address' absent de l'IPN CoinPayments");
            return Optional.empty();
        }

        // Lecture sans verrou + rattachement du log AVANT toute section verrouillée.
        Transaction probe = transactionRepository.findByDepositAddress(address).orElse(null);
        if (probe == null) {
            log.warn("IPN CoinPayments pour une adresse inconnue : {}", address);
            webhookLogService.markIgnoredDuplicate(logId);
            return Optional.empty();
        }
        webhookLogService.attachTransaction(logId, probe);
        String reference = probe.getReference();

        IpnResult result = transactionTemplate.execute(status -> handleDeposit(reference, params));

        switch (result.kind()) {
            case PROCESSED -> webhookLogService.markProcessed(logId);
            case IGNORED -> webhookLogService.markIgnoredDuplicate(logId);
            case REVIEW -> webhookLogService.markProcessingFailed(logId, result.message());
        }
        return Optional.ofNullable(result.payoutReference());
    }

    private IpnResult handleDeposit(String reference, Map<String, String> p) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference)
                .orElseThrow(() -> new IllegalStateException("Transaction disparue : " + reference));

        String txnId = p.get("txn_id");
        int confirms = parseInt(p.get("confirms"));
        int statusCode = parseInt(p.get("status"));
        boolean complete = statusCode >= 100 || statusCode == 2
                || (t.getRequiredConfirmations() != null && confirms >= t.getRequiredConfirmations());
        TransactionStatus current = t.getStatus();

        // Dépôt reçu après expiration / annulation / échec : à tracer et à rembourser, jamais ignoré.
        if (current == TransactionStatus.EXPIRED || current == TransactionStatus.CANCELLED
                || current == TransactionStatus.FAILED) {
            if (statusCode < 0 || !complete) {
                return IpnResult.ignored("Notification sans dépôt confirmé sur transaction " + current);
            }
            BigDecimal received = receivedUsdt(p, t);
            if (received == null) {
                return IpnResult.review("Dépôt tardif sur transaction " + current + " : montant/devise illisibles");
            }
            t.setOnChainTxHash(txnId);
            settlement.refundLateDeposit(t, received,
                    "Dépôt de " + received + " USDT reçu après passage en " + current + " : remboursement à traiter");
            return IpnResult.processed();
        }

        // Toute autre transaction que AWAITING_DEPOSIT / DEPOSIT_DETECTED : doublon ou notification tardive.
        if (current != TransactionStatus.AWAITING_DEPOSIT && current != TransactionStatus.DEPOSIT_DETECTED) {
            return IpnResult.ignored("Statut courant " + current + " : notification ignorée");
        }

        t.setOnChainTxHash(txnId);
        t.setCurrentConfirmations(confirms);

        if (statusCode < 0) {
            settlement.fail(t, "Dépôt on-chain signalé en échec par CoinPayments (status " + statusCode + ")");
            return IpnResult.processed();
        }

        if (!complete) {
            if (current == TransactionStatus.AWAITING_DEPOSIT) {
                t.setStatus(TransactionStatus.DEPOSIT_DETECTED);
            }
            transactionRepository.save(t);
            return IpnResult.processed();
        }

        BigDecimal received = receivedUsdt(p, t);
        if (received == null) {
            transactionRepository.save(t);
            return IpnResult.review("Dépôt confirmé mais montant ou devise illisibles (amount="
                    + p.get("amount") + ", currency=" + p.get("currency") + ") : revue manuelle");
        }

        BigDecimal expected = t.getAmountUsdt();
        BigDecimal tolerance = systemConfigService.getDepositUnderpaymentToleranceUsdt();

        if (expected.subtract(received).compareTo(tolerance) > 0) {
            settlement.confirmDeposit(t, received);
            settlement.refund(t, "Dépôt insuffisant : " + received + " USDT reçus pour " + expected + " attendus");
            return IpnResult.processed();
        }

        settlement.confirmDeposit(t, received);
        BigDecimal excess = received.subtract(expected);
        if (excess.compareTo(tolerance) > 0) {
            settlement.recordExcess(t, excess);
        }
        settlement.startPayout(t);
        return IpnResult.processedWithPayout(t.getReference());
    }

    /** Montant reçu si la devise est bien un USDT (ou le code surchargé en local, ex. LTCT). */
    private BigDecimal receivedUsdt(Map<String, String> p, Transaction t) {
        String currency = p.get("currency");
        if (currency == null || currency.isBlank()) {
            return null;
        }
        String upper = currency.trim().toUpperCase(Locale.ROOT);
        String expectedCode = null;
        if (coinPaymentsProperties.getCoinCodes() != null && t.getCryptoNetwork() != null) {
            expectedCode = coinPaymentsProperties.getCoinCodes().get(t.getCryptoNetwork().getNetworkCode());
        }
        boolean matchesConfiguredCode = expectedCode != null
                && upper.equals(expectedCode.trim().toUpperCase(Locale.ROOT));
        if (!upper.startsWith("USDT") && !matchesConfiguredCode) {
            return null;
        }
        String rawAmount = p.get("amount");
        if (rawAmount == null || rawAmount.isBlank()) {
            return null;
        }
        try {
            BigDecimal amount = new BigDecimal(rawAmount.trim());
            return amount.signum() > 0 ? amount : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ callback PayDunya

    @Override
    public void processPayDunyaCallback(String rawBody, PaymentWebhookLog logEntry) {
        UUID logId = logEntry.getId();
        JsonNode json;
        try {
            json = objectMapper.readTree(rawBody);
        } catch (JsonProcessingException e) {
            webhookLogService.markProcessingFailed(logId, "Payload JSON illisible : " + e.getMessage());
            return;
        }

        String disburseId = json.path("disburse_id").asText(null);
        String token = json.path("token").asText(null);

        Transaction t = null;
        if (disburseId != null && !disburseId.isBlank()) {
            t = transactionRepository.findByReference(disburseId).orElse(null);
        }
        if (t == null && token != null && !token.isBlank()) {
            t = transactionRepository.findByPayoutProviderReference(token).orElse(null);
        }
        if (t == null) {
            log.warn("Callback PayDunya sans transaction correspondante (disburse_id={})", disburseId);
            webhookLogService.markIgnoredDuplicate(logId);
            return;
        }

        webhookLogService.attachTransaction(logId, t);

        if (t.getStatus() != TransactionStatus.PAYMENT_PROCESSING) {
            webhookLogService.markIgnoredDuplicate(logId);
            return;
        }
        if (t.getPayoutProviderReference() == null || t.getPayoutProviderReference().isBlank()) {
            webhookLogService.markProcessingFailed(logId,
                    "Callback reçu avant enregistrement du jeton : la réconciliation tranchera");
            return;
        }

        // Le contenu du callback n'est JAMAIS cru : il déclenche une relecture authentifiée du statut.
        reconcilePaymentProcessing(t.getReference());
        webhookLogService.markProcessed(logId);
    }

    // ------------------------------------------------------------------ réconciliation

    @Override
    public void reconcilePaymentProcessing(String reference) {
        Transaction snapshot = transactionRepository.findByReference(reference).orElse(null);
        if (snapshot == null || snapshot.getStatus() != TransactionStatus.PAYMENT_PROCESSING) {
            return;
        }

        String token = snapshot.getPayoutProviderReference();
        if (token == null || token.isBlank()) {
            reconcileWithoutToken(snapshot);
            return;
        }

        PayoutStatus providerStatus = mobileMoneyPayoutStatusService.queryStatus(reference, token);
        Decision decision = transactionTemplate.execute(status -> applyProviderStatus(reference, providerStatus));

        if (decision == Decision.RESUBMIT) {
            try {
                mobileMoneyPayoutService.submitPayoutOrder(reference, token);
                log.info("Ordre {} soumis à nouveau avec son jeton existant", reference);
            } catch (ExternalProviderException ex) {
                log.warn("Nouvelle soumission impossible pour {} : {}", reference, ex.getMessage());
            }
        }
    }

    /** Sans jeton, aucun fonds n'a pu partir : on réessaie la création, puis on rembourse au seuil dur. */
    private void reconcileWithoutToken(Transaction snapshot) {
        if (minutesSincePayoutRequested(snapshot) >= systemConfigService.getPaymentProcessingHardFailureThresholdMinutes()) {
            transactionTemplate.executeWithoutResult(status -> {
                Transaction t = transactionRepository.findByReferenceForUpdate(snapshot.getReference()).orElse(null);
                if (t != null && t.getStatus() == TransactionStatus.PAYMENT_PROCESSING
                        && (t.getPayoutProviderReference() == null || t.getPayoutProviderReference().isBlank())) {
                    settlement.refund(t, "Aucun ordre de versement n'a pu être créé chez PayDunya dans le délai imparti (aucun fonds envoyé)");
                }
            });
        } else {
            payoutExecutionService.executePayout(snapshot.getReference());
        }
    }

    private Decision applyProviderStatus(String reference, PayoutStatus providerStatus) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getStatus() != TransactionStatus.PAYMENT_PROCESSING) {
            return Decision.DONE;
        }
        switch (providerStatus) {
            case SUCCEEDED -> {
                settlement.complete(t);
                log.info("Transaction {} COMPLETED (versement confirmé par PayDunya)", reference);
                return Decision.DONE;
            }
            case FAILED -> {
                settlement.refund(t, "Versement Mobile Money échoué (confirmé par PayDunya)");
                return Decision.DONE;
            }
            case CREATED -> {
                return Decision.RESUBMIT;
            }
            default -> {
                // PENDING / UNKNOWN : jamais de remboursement automatique, les fonds peuvent encore partir.
                long minutes = minutesSincePayoutRequested(t);
                if (minutes >= systemConfigService.getPaymentProcessingHardFailureThresholdMinutes()) {
                    log.error("MANUAL_REVIEW : transaction {} en statut {} chez PayDunya depuis {} min. "
                            + "Vérifier sur le tableau de bord PayDunya avant toute décision.", reference, providerStatus, minutes);
                }
                return Decision.WAIT;
            }
        }
    }

    private long minutesSincePayoutRequested(Transaction t) {
        Instant since = t.getPayoutRequestedAt() != null ? t.getPayoutRequestedAt() : t.getUpdatedAt();
        return Duration.between(since, Instant.now(clock)).toMinutes();
    }

    // ------------------------------------------------------------------ utilitaires

    private Map<String, String> parseFormUrlEncoded(String rawBody) {
        Map<String, String> result = new LinkedHashMap<>();
        if (rawBody == null || rawBody.isBlank()) {
            return result;
        }
        for (String pair : rawBody.split("&")) {
            int idx = pair.indexOf('=');
            if (idx < 0) {
                continue;
            }
            result.put(URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8));
        }
        return result;
    }

    private int parseInt(String value) {
        try {
            return value == null ? 0 : Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
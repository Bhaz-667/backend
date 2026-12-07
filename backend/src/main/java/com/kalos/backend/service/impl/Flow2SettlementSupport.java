package com.kalos.backend.service.impl;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
import com.kalos.backend.enums.PayoutAggregator;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

/**
 * Transitions d'état et écritures comptables du Flux 2. Aucune annotation transactionnelle : s'exécute dans la
 * transaction de l'appelant, qui doit détenir le verrou pessimiste.
 *
 * Écritures :
 *  - collecte confirmée : FCFA_COLLECTION DEBIT  (montant brut, XOF)
 *  - retrait réussi     : USDT_HOLDING CREDIT (net envoyé) + COMMISSION_REVENUE CREDIT (commission, USDT)
 *  - remboursement      : REFUND_PAYABLE CREDIT (FCFA à rendre au payeur, XOF)
 * La commission n'est reconnue qu'à la finalisation : jamais sur une transaction remboursée.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class Flow2SettlementSupport {

    private static final String USDT = "USDT";
    private static final String XOF = "XOF";

    private final TransactionRepository transactionRepository;
    private final TransactionLedgerRepository transactionLedgerRepository;
    private final Clock clock;

    public void markPaymentDetected(Transaction t) {
        transition(t, TransactionStatus.MOBILE_MONEY_PAYMENT_DETECTED);
        transactionRepository.save(t);
    }

    public void confirmCollection(Transaction t) {
        transition(t, TransactionStatus.MOBILE_MONEY_PAYMENT_CONFIRMED);
        transactionRepository.save(t);
        addEntry(t, LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, t.getAmountFcfa(), XOF,
                "Encaissement Mobile Money confirmé");
    }

    /** Démarre le retrait : l'horloge payoutRequestedAt sert de référence aux seuils de réconciliation. */
    public void startCryptoPayout(Transaction t) {
        transition(t, TransactionStatus.CRYPTO_PAYOUT_PROCESSING);
        t.setPayoutRequestedAt(Instant.now(clock));
        t.setPayoutAggregator(PayoutAggregator.COINPAYMENTS);
        transactionRepository.save(t);
    }

    public void completePayout(Transaction t, String txHash) {
        transition(t, TransactionStatus.COMPLETED);
        t.setCompletedAt(Instant.now(clock));
        if (txHash != null && !txHash.isBlank()) {
            t.setOnChainTxHash(txHash);
        }
        transactionRepository.save(t);
        addEntry(t, LedgerEntryType.CREDIT, LedgerAccountCode.USDT_HOLDING, t.getNetPayoutUsdt(), USDT,
                "USDT envoyés à l'utilisateur (tx " + t.getOnChainTxHash() + ")");
        addEntry(t, LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, t.getCommissionUsdt(), USDT,
                "Commission KALOS (1 %) reconnue à la finalisation du retrait");
    }

    /** FCFA encaissés mais USDT non livrables : créance de remboursement en FCFA (remboursement manuel). */
    public void refundCollected(Transaction t, String reason) {
        transition(t, TransactionStatus.REFUNDED);
        t.setFailureReason(truncate(reason));
        transactionRepository.save(t);
        addEntry(t, LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, t.getAmountFcfa(), XOF,
                "FCFA à rembourser au payeur : " + reason);
        log.warn("Transaction {} REFUNDED ({}). Remboursement FCFA à traiter manuellement.", t.getReference(), reason);
    }

    /** Paiement confirmé après expiration / annulation / échec : on trace l'encaissement puis on le marque à rembourser. */
    public void refundLateCollection(Transaction t, String reason) {
        addEntry(t, LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, t.getAmountFcfa(), XOF,
                "Encaissement Mobile Money tardif");
        refundCollected(t, reason);
    }

    public void expire(Transaction t) {
        transition(t, TransactionStatus.EXPIRED);
        transactionRepository.save(t);
    }

    public void fail(Transaction t, String reason) {
        transition(t, TransactionStatus.FAILED);
        t.setFailureReason(truncate(reason));
        transactionRepository.save(t);
    }

    private void transition(Transaction t, TransactionStatus target) {
        if (!t.getStatus().canTransitionTo(target)) {
            throw new IllegalStateException("Transition interdite pour " + t.getReference()
                    + " : " + t.getStatus() + " -> " + target);
        }
        t.setStatus(target);
    }

    private void addEntry(Transaction t, LedgerEntryType type, LedgerAccountCode account, BigDecimal amount,
                          String currency, String description) {
        if (amount == null || amount.signum() <= 0) {
            return; // contrainte @Positive / CHECK (amount > 0)
        }
        transactionLedgerRepository.save(TransactionLedger.builder()
                .transaction(t)
                .entryType(type)
                .accountCode(account)
                .amount(amount)
                .currency(currency)
                .description(truncate(description))
                .build());
    }

    private String truncate(String text) {
        return text != null && text.length() > 255 ? text.substring(0, 255) : text;
    }
}
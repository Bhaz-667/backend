package com.kalos.backend.service.impl;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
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
 * Transitions d'état et écritures comptables de la transaction, regroupées en un seul endroit.
 * Aucune annotation transactionnelle : ces méthodes s'exécutent dans la transaction de l'appelant,
 * qui doit détenir le verrou pessimiste sur la transaction.
 *
 * Règles comptables :
 *  - dépôt confirmé  : USDT_HOLDING DEBIT (montant réellement reçu)
 *  - versement réussi : FCFA_PAYOUT DEBIT (net) + COMMISSION_REVENUE CREDIT (la commission n'est
 *    reconnue qu'à ce moment-là : jamais sur une transaction remboursée)
 *  - remboursement   : REFUND_PAYABLE CREDIT (montant USDT reçu)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TransactionSettlementSupport {

    private static final String USDT = "USDT";
    private static final String XOF = "XOF";

    private final TransactionRepository transactionRepository;
    private final TransactionLedgerRepository transactionLedgerRepository;
    private final Clock clock;

    /** Dépôt confirmé on-chain et conforme : écriture comptable + passage en DEPOSIT_CONFIRMED. */
    public void confirmDeposit(Transaction transaction, BigDecimal receivedUsdt) {
        transition(transaction, TransactionStatus.DEPOSIT_CONFIRMED);
        recordDeposit(transaction, receivedUsdt);
        transactionRepository.save(transaction);
    }

    /** Démarre le versement : l'horloge payoutRequestedAt sert de référence aux seuils de réconciliation. */
    public void startPayout(Transaction transaction) {
        transition(transaction, TransactionStatus.PAYMENT_PROCESSING);
        transaction.setPayoutRequestedAt(Instant.now(clock));
        transactionRepository.save(transaction);
    }

    public void complete(Transaction transaction) {
        transition(transaction, TransactionStatus.COMPLETED);
        transaction.setCompletedAt(Instant.now(clock));
        transactionRepository.save(transaction);

        addEntry(transaction, LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_PAYOUT,
                transaction.getNetPayoutFcfa(), XOF, "Versement Mobile Money confirmé");
        addEntry(transaction, LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE,
                transaction.getCommissionFcfa(), XOF, "Commission KALOS reconnue à la finalisation du versement");
    }

    /** Remboursement dû à l'utilisateur (échec après dépôt confirmé, dépôt insuffisant). Remboursement on-chain manuel. */
    public void refund(Transaction transaction, String reason) {
        transition(transaction, TransactionStatus.REFUNDED);
        transaction.setFailureReason(truncate(reason));
        transactionRepository.save(transaction);

        BigDecimal due = transaction.getDepositReceivedUsdt() != null
                ? transaction.getDepositReceivedUsdt() : transaction.getAmountUsdt();
        addEntry(transaction, LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, due, USDT,
                "Créance de remboursement : " + reason);

        log.warn("Transaction {} REFUNDED ({}). Remboursement on-chain à traiter manuellement.",
                transaction.getReference(), reason);
    }

    /** Dépôt reçu après expiration/annulation/échec : on trace les fonds reçus puis on les marque à rembourser. */
    public void refundLateDeposit(Transaction transaction, BigDecimal receivedUsdt, String reason) {
        recordDeposit(transaction, receivedUsdt);
        refund(transaction, reason);
    }

    /** Excédent de dépôt (reçu > attendu) : créance de remboursement séparée, versement inchangé. */
    public void recordExcess(Transaction transaction, BigDecimal excessUsdt) {
        addEntry(transaction, LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, excessUsdt, USDT,
                "Excédent de dépôt à rembourser");
        log.warn("Transaction {} : excédent de {} USDT à rembourser manuellement.",
                transaction.getReference(), excessUsdt);
    }

    public void fail(Transaction transaction, String reason) {
        transition(transaction, TransactionStatus.FAILED);
        transaction.setFailureReason(truncate(reason));
        transactionRepository.save(transaction);
    }

    private void recordDeposit(Transaction transaction, BigDecimal receivedUsdt) {
        transaction.setDepositReceivedUsdt(receivedUsdt);
        transactionRepository.save(transaction);
        addEntry(transaction, LedgerEntryType.DEBIT, LedgerAccountCode.USDT_HOLDING, receivedUsdt, USDT,
                "Dépôt USDT confirmé on-chain (tx " + transaction.getOnChainTxHash() + ")");
    }

    private void transition(Transaction transaction, TransactionStatus target) {
        if (!transaction.getStatus().canTransitionTo(target)) {
            throw new IllegalStateException("Transition interdite pour " + transaction.getReference()
                    + " : " + transaction.getStatus() + " -> " + target);
        }
        transaction.setStatus(target);
    }

    private void addEntry(Transaction transaction, LedgerEntryType type, LedgerAccountCode account,
                          BigDecimal amount, String currency, String description) {
        if (amount == null || amount.signum() <= 0) {
            return; // une écriture nulle n'a pas de sens (contrainte @Positive)
        }
        transactionLedgerRepository.save(TransactionLedger.builder()
                .transaction(transaction)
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
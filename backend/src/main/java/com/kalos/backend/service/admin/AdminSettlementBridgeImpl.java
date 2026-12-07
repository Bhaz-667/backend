package com.kalos.backend.service.admin;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.TransactionWebhookProcessingService;
import com.kalos.backend.util.LedgerLineDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Point UNIQUE de contact entre le back-office et la logique de règlement des Phases D/E.
 * Les appels marqués ALIGN-B1/B2 sont des signatures que je n'ai pas vues. reconcile est désormais branché
 * sur les méthodes réelles que vous m'avez indiquées.
 */
@Component
@RequiredArgsConstructor
public class AdminSettlementBridgeImpl implements AdminSettlementBridge {

    private final TransactionSettlementSupport flux1Settlement;                       // ALIGN-B1 : type et package
    private final Flow2SettlementSupport flux2Settlement;                             // ALIGN-B1 : type et package
    private final TransactionLedgerRepository ledgerRepository;
    private final TransactionWebhookProcessingService webhookProcessingService;       // Flux 1 : méthode réelle
    private final CryptoPayoutService cryptoPayoutService;                            // Flux 2 : voir ALIGN-A1

    @Override
    public void completeFlux1(Transaction tx, String payoutProviderReference) {
        flux1Settlement.complete(tx, payoutProviderReference);                        // ALIGN-B2
    }

    @Override
    public void completeFlux2(Transaction tx, String onChainTxHash, String payoutProviderReference) {
        flux2Settlement.completePayout(tx, onChainTxHash, payoutProviderReference);   // ALIGN-B2
    }

    @Override
    public void refundFlux1(Transaction tx, String reason) {
        flux1Settlement.refund(tx, reason);                                           // ALIGN-B2
    }

    @Override
    public void refundFlux2(Transaction tx, String reason) {
        flux2Settlement.refundCollected(tx, reason);                                  // ALIGN-B2
    }

    @Override
    public void postRefundSettlement(Transaction tx, List<LedgerLineDraft> drafts, String description) {
        for (LedgerLineDraft d : drafts) {
            ledgerRepository.save(TransactionLedger.builder()                         // ALIGN-B3 : champs du builder
                    .transaction(tx)
                    .entryType(d.type())
                    .accountCode(d.account())
                    .currency(d.currency())
                    .amount(d.amount())
                    .description(description)
                    .build());
        }
    }

    /** Relecture du statut chez le fournisseur. Aucun envoi n'est jamais initié ici (garde dans le service F3). */
    @Override
    public void reconcile(Transaction tx) {
        if (tx.getDirection() == TransactionDirection.MOBILE_MONEY_TO_CRYPTO) {
            cryptoPayoutService.reconcileCryptoPayout(tx.getReference());             // ALIGN-A1 : voir §2
        } else {
            webhookProcessingService.reconcilePaymentProcessing(tx.getReference());   // méthode réelle (Flux 1)
        }
    }
}
package com.kalos.backend.service.admin;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.TransactionWebhookProcessingService;
import com.kalos.backend.service.impl.Flow2SettlementSupport;
import com.kalos.backend.service.impl.TransactionSettlementSupport;
import com.kalos.backend.util.LedgerLineDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Point UNIQUE de contact entre le back-office et la logique de règlement des Phases D/E.
 */
@Component
@RequiredArgsConstructor
public class AdminSettlementBridgeImpl implements AdminSettlementBridge {

    private final TransactionSettlementSupport flux1Settlement;
    private final Flow2SettlementSupport flux2Settlement;
    private final TransactionLedgerRepository ledgerRepository;
    private final TransactionWebhookProcessingService webhookProcessingService;
    private final CryptoPayoutService cryptoPayoutService;

    @Override
    public void completeFlux1(Transaction tx, String payoutProviderReference) {
        if (payoutProviderReference != null && !payoutProviderReference.isBlank()) {
            tx.setPayoutProviderReference(payoutProviderReference);
        }
        flux1Settlement.complete(tx);
    }

    @Override
    public void completeFlux2(Transaction tx, String onChainTxHash, String payoutProviderReference) {
        if (payoutProviderReference != null && !payoutProviderReference.isBlank()) {
            tx.setPayoutProviderReference(payoutProviderReference);
        }
        flux2Settlement.completePayout(tx, onChainTxHash);
    }

    @Override
    public void refundFlux1(Transaction tx, String reason) {
        flux1Settlement.refund(tx, reason);
    }

    @Override
    public void refundFlux2(Transaction tx, String reason) {
        flux2Settlement.refundCollected(tx, reason);
    }

    @Override
    public void postRefundSettlement(Transaction tx, List<LedgerLineDraft> drafts, String description) {
        for (LedgerLineDraft d : drafts) {
            ledgerRepository.save(TransactionLedger.builder()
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
            cryptoPayoutService.reconcileCryptoPayout(tx.getReference());
        } else {
            webhookProcessingService.reconcilePaymentProcessing(tx.getReference());
        }
    }
}
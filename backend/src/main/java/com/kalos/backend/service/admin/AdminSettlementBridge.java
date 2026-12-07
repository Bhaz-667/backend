package com.kalos.backend.service.admin;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.util.LedgerLineDraft;

import java.util.List;

/**
 * Point UNIQUE de contact entre le back-office et la logique de règlement des Phases D/E. Toutes les méthodes
 * s'exécutent dans la transaction de l'appelant, sous le verrou de findByReferenceForUpdate, sauf reconcile.
 */
public interface AdminSettlementBridge {

    /** Flux 1 : passe COMPLETED et poste les écritures de fin de payout (celles du flux normal). */
    void completeFlux1(Transaction tx, String payoutProviderReference);

    /** Flux 2 : passe COMPLETED et poste les écritures de fin de retrait (celles du flux normal). */
    void completeFlux2(Transaction tx, String onChainTxHash, String payoutProviderReference);

    /** Flux 1 : passe REFUNDED et constate la créance REFUND_PAYABLE (USDT), comme le remboursement automatique. */
    void refundFlux1(Transaction tx, String reason);

    /** Flux 2 : passe REFUNDED et constate la créance REFUND_PAYABLE (XOF), comme le remboursement automatique. */
    void refundFlux2(Transaction tx, String reason);

    /** Écrit les lignes de solde de la créance (déjà vérifiées équilibrées). */
    void postRefundSettlement(Transaction tx, List<LedgerLineDraft> drafts, String description);

    /** Relit le statut chez le fournisseur et applique le flux normal. Ne lance JAMAIS un envoi. Gère son propre verrou. */
    void reconcile(Transaction tx);
}
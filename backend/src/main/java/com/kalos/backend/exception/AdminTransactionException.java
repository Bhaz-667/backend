package com.kalos.backend.exception;

import com.kalos.backend.enums.TransactionStatus;
import org.springframework.http.HttpStatus;

public class AdminTransactionException extends KalosBusinessException {

    private AdminTransactionException(String code, String message, HttpStatus status) {
        super(code, message, status);
    }

    public static AdminTransactionException notFound() {
        return new AdminTransactionException("TRANSACTION_NOT_FOUND", "Transaction introuvable.", HttpStatus.NOT_FOUND);
    }

    public static AdminTransactionException invalidState(String action, TransactionStatus status) {
        return new AdminTransactionException("INVALID_TRANSACTION_STATE",
            "L'action " + action + " n'est pas possible dans l'état " + status + ".", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException invalidEvidence(String message) {
        return new AdminTransactionException("INVALID_EVIDENCE", message, HttpStatus.BAD_REQUEST);
    }

    public static AdminTransactionException evidenceConflict() {
        return new AdminTransactionException("EVIDENCE_CONFLICT",
            "Une preuve différente est déjà enregistrée pour cette transaction.", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException evidenceAlreadyUsed() {
        return new AdminTransactionException("EVIDENCE_ALREADY_USED",
            "Cette référence est déjà rattachée à une autre transaction.", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException payoutReferenceExists() {
        return new AdminTransactionException("PAYOUT_REFERENCE_EXISTS",
            "Une référence fournisseur existe : un versement a pu partir. Lancez d'abord une réconciliation.", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException reconciliationBlocked() {
        return new AdminTransactionException("AMBIGUOUS_PAYOUT_REQUIRES_MANUAL_RESOLUTION",
            "Envoi ambigu non résolu : utilisez force-complete ou force-refund après vérification chez le fournisseur.", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException noOpenRefundPayable() {
        return new AdminTransactionException("NO_OPEN_REFUND_PAYABLE",
            "Aucune créance REFUND_PAYABLE ouverte pour cette transaction.", HttpStatus.CONFLICT);
    }

    public static AdminTransactionException invalidFilter(String message) {
        return new AdminTransactionException("INVALID_FILTER", message, HttpStatus.BAD_REQUEST);
    }
}
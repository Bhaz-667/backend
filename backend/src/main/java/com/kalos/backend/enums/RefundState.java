package com.kalos.backend.enums;

/** État de remboursement exposé au back-office (REFUNDED seul ne dit pas si le client a été payé). */
public enum RefundState {
    /** Transaction non remboursée. */
    NOT_APPLICABLE,
    /** REFUNDED, créance REFUND_PAYABLE ouverte : le remboursement reste à exécuter. */
    PENDING,
    /** REFUNDED et preuve d'exécution enregistrée (refund_executed_at renseigné). */
    EXECUTED
}
package com.kalos.backend.util;

import com.kalos.backend.enums.RefundState;
import com.kalos.backend.enums.TransactionStatus;

import java.util.EnumSet;
import java.util.Set;

import static com.kalos.backend.enums.TransactionStatus.*;

/** Tables d'éligibilité des commandes admin. Aucun moyen de forcer un statut arbitraire. flux2 = Mobile Money -> Crypto. */
public final class AdminResolutionRules {

    private static final Set<TransactionStatus> FLUX1_REFUNDABLE = EnumSet.of(DEPOSIT_CONFIRMED, PAYMENT_PROCESSING);
    private static final Set<TransactionStatus> FLUX2_REFUNDABLE = EnumSet.of(MOBILE_MONEY_PAYMENT_CONFIRMED, CRYPTO_PAYOUT_PROCESSING);

    private AdminResolutionRules() {
    }

    public static boolean canForceComplete(boolean flux2, TransactionStatus status) {
        return status == (flux2 ? CRYPTO_PAYOUT_PROCESSING : PAYMENT_PROCESSING);
    }

    public static boolean canForceRefund(boolean flux2, TransactionStatus status) {
        return (flux2 ? FLUX2_REFUNDABLE : FLUX1_REFUNDABLE).contains(status);
    }

    public static boolean canReconcile(boolean flux2, TransactionStatus status) {
        return canForceComplete(flux2, status);
    }

    /** Une relecture chez le fournisseur n'est sûre (requête, jamais d'envoi) que si une référence fournisseur existe. */
    public static boolean reconciliationIsQueryOnly(boolean hasProviderReference) {
        return hasProviderReference;
    }

    public static boolean canMarkRefundExecuted(TransactionStatus status, boolean refundAlreadyExecuted) {
        return status == REFUNDED && !refundAlreadyExecuted;
    }

    public static RefundState refundState(TransactionStatus status, boolean refundExecuted) {
        if (status != REFUNDED) {
            return RefundState.NOT_APPLICABLE;
        }
        return refundExecuted ? RefundState.EXECUTED : RefundState.PENDING;
    }
}
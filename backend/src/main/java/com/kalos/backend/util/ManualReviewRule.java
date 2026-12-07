package com.kalos.backend.util;

import com.kalos.backend.enums.TransactionStatus;

import java.time.Duration;
import java.time.Instant;

import static com.kalos.backend.enums.TransactionStatus.*;

/** MANUAL_REVIEW n'est pas un statut : condition dérivée. Flux 2 : envoi tenté sans référence de retrait, ou versement trop long. Flux 1 : paiement en cours trop long. */
public final class ManualReviewRule {

    private ManualReviewRule() {
    }

    public static boolean isManualReview(boolean flux2, TransactionStatus status, boolean payoutAttemptMarkerSet,
                                         boolean hasProviderReference, Instant processingSince, Instant now,
                                         Duration stuckThreshold) {
        boolean inPayoutPhase = status == (flux2 ? CRYPTO_PAYOUT_PROCESSING : PAYMENT_PROCESSING);
        if (!inPayoutPhase) {
            return false;
        }
        if (flux2 && payoutAttemptMarkerSet && !hasProviderReference) {
            return true;
        }
        return processingSince != null && processingSince.plus(stuckThreshold).isBefore(now);
    }
}
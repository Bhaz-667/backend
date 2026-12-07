package com.kalos.backend.enums;

/**
 * Machine à états de la transaction KALOS (les deux flux partagent l'enum ; leurs états propres sont disjoints).
 *
 * Flux 1 (Crypto -> Mobile Money) :
 *   PENDING -> AWAITING_DEPOSIT -> DEPOSIT_DETECTED -> DEPOSIT_CONFIRMED -> PAYMENT_PROCESSING -> COMPLETED
 *
 * Flux 2 (Mobile Money -> Crypto) :
 *   PENDING -> AWAITING_MOBILE_MONEY_PAYMENT -> MOBILE_MONEY_PAYMENT_DETECTED -> MOBILE_MONEY_PAYMENT_CONFIRMED
 *           -> CRYPTO_PAYOUT_PROCESSING -> COMPLETED
 *
 * Règle commune : tout échec APRÈS encaissement confirmé (crypto ou FCFA) aboutit à REFUNDED, jamais à FAILED.
 * Un paiement confirmé tardivement sur une transaction EXPIRED / CANCELLED / FAILED aboutit aussi à REFUNDED.
 */
public enum TransactionStatus {

    PENDING,

    // --- Flux 1 ---
    AWAITING_DEPOSIT,
    DEPOSIT_DETECTED,
    DEPOSIT_CONFIRMED,
    PAYMENT_PROCESSING,

    // --- Flux 2 ---
    /** Collecte créée chez PayDunya, en attente de la validation du paiement par l'utilisateur sur son téléphone. */
    AWAITING_MOBILE_MONEY_PAYMENT,
    /** Demande de paiement poussée sur le téléphone de l'utilisateur (paiement initié, pas encore confirmé). */
    MOBILE_MONEY_PAYMENT_DETECTED,
    /** Encaissement FCFA confirmé par PayDunya (relecture authentifiée). */
    MOBILE_MONEY_PAYMENT_CONFIRMED,
    /** Retrait USDT sortant demandé à CoinPayments. */
    CRYPTO_PAYOUT_PROCESSING,

    COMPLETED,
    FAILED,
    EXPIRED,
    CANCELLED,
    REFUNDED;

    public boolean canTransitionTo(TransactionStatus target) {
        return switch (this) {
            case PENDING -> target == AWAITING_DEPOSIT || target == AWAITING_MOBILE_MONEY_PAYMENT
                    || target == FAILED || target == CANCELLED || target == EXPIRED;

            case AWAITING_DEPOSIT -> target == DEPOSIT_DETECTED || target == DEPOSIT_CONFIRMED
                    || target == EXPIRED || target == CANCELLED || target == FAILED;
            case DEPOSIT_DETECTED -> target == DEPOSIT_CONFIRMED || target == FAILED || target == EXPIRED;
            case DEPOSIT_CONFIRMED -> target == PAYMENT_PROCESSING || target == REFUNDED;
            case PAYMENT_PROCESSING -> target == COMPLETED || target == REFUNDED;

            case AWAITING_MOBILE_MONEY_PAYMENT -> target == MOBILE_MONEY_PAYMENT_DETECTED
                    || target == MOBILE_MONEY_PAYMENT_CONFIRMED
                    || target == EXPIRED || target == CANCELLED || target == FAILED;
            case MOBILE_MONEY_PAYMENT_DETECTED -> target == MOBILE_MONEY_PAYMENT_CONFIRMED
                    || target == FAILED || target == EXPIRED;
            case MOBILE_MONEY_PAYMENT_CONFIRMED -> target == CRYPTO_PAYOUT_PROCESSING || target == REFUNDED;
            case CRYPTO_PAYOUT_PROCESSING -> target == COMPLETED || target == REFUNDED;

            // Paiement reçu après coup : tracé puis remboursé, jamais ignoré.
            case EXPIRED, CANCELLED, FAILED -> target == REFUNDED;
            case COMPLETED, REFUNDED -> false;
        };
    }

    public boolean isTerminal() {
        return this == COMPLETED || this == REFUNDED;
    }
}
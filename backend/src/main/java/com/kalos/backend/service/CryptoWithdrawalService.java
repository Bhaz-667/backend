package com.kalos.backend.service;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigDecimal;

/** Port de retrait crypto sortant (implémenté par l'adaptateur CoinPayments). */
public interface CryptoWithdrawalService {

    /**
     * Crée un retrait. NON IDEMPOTENT chez le fournisseur.
     * @throws com.kalos.backend.exception.CryptoWithdrawalRejectedException aucun retrait créé (certain)
     * @throws com.kalos.backend.exception.ExternalProviderException résultat AMBIGU : ne jamais rejouer sans vérification
     */
    String createWithdrawal(String transactionReference, CryptoNetworkCode network, BigDecimal amountUsdt, String address);

    /** Relit l'état d'un retrait. Ne lève jamais : fournisseur injoignable => UNKNOWN. */
    WithdrawalInfo getWithdrawalInfo(String withdrawalId);

    enum WithdrawalStatus { COMPLETED, CANCELLED, AWAITING_CONFIRMATION, PENDING, UNKNOWN }

    record WithdrawalInfo(WithdrawalStatus status, String txHash) {
        public static WithdrawalInfo unknown() {
            return new WithdrawalInfo(WithdrawalStatus.UNKNOWN, null);
        }
    }
}
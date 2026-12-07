package com.kalos.backend.service;

import com.kalos.backend.entity.PaymentWebhookLog;

public interface CryptoPayoutService {

    /** Exécute le retrait USDT, HORS transaction BDD. Idempotent : ne crée jamais deux retraits. */
    void executePayout(String transactionReference);

    /** IPN de retrait CoinPayments : simple déclencheur, l'état réel est relu via get_withdrawal_info. */
    void handleWithdrawalIpn(String withdrawalId, PaymentWebhookLog logEntry);

    void reconcileCryptoPayout(String transactionReference);

    /** Job : relit les retraits en cours depuis plus longtemps que le seuil doux. Retourne le nombre examiné. */
    int reconcileStaleCryptoPayouts();
}
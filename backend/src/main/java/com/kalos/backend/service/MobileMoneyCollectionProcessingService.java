package com.kalos.backend.service;

import com.kalos.backend.entity.PaymentWebhookLog;

import java.util.Optional;

public interface MobileMoneyCollectionProcessingService {

    /** Le callback PayDunya n'est qu'un déclencheur : le statut réel est relu via confirm. Retourne la référence à payer en crypto, si besoin. */
    Optional<String> processCollectCallback(String rawBody, PaymentWebhookLog logEntry);

    /** Relit le statut de la collecte et applique le résultat. Retourne la référence dont le retrait doit être exécuté. */
    Optional<String> reconcileCollection(String transactionReference);

    /** Job : relit les collectes en attente puis expire celles dont le délai est dépassé. Retourne le nombre expiré. */
    int reconcilePendingAndExpire();
}
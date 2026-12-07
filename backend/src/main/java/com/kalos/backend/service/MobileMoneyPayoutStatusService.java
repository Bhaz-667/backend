package com.kalos.backend.service;

/**
 * Port de consultation du statut d'un versement déjà déclenché. Utilisé exclusivement par
 * le job de réconciliation (Étape 8) pour rattraper les transactions bloquées en
 * PAYMENT_PROCESSING (callback PayDunya jamais reçu, perdu, ou en retard).
 */
public interface MobileMoneyPayoutStatusService {

    PayoutStatus queryStatus(String transactionReference, String providerReference);
}
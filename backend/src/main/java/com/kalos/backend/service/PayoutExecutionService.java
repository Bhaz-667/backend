package com.kalos.backend.service;

/**
 * Exécute le versement Mobile Money d'une transaction en PAYMENT_PROCESSING, HORS de toute
 * transaction de base de données (aucun verrou n'est tenu pendant les appels HTTP).
 * Idempotent : peut être rappelé (webhook, réconciliation) sans risque de double versement.
 */
public interface PayoutExecutionService {

    void executePayout(String transactionReference);
}
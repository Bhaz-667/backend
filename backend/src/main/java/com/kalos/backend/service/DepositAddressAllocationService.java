package com.kalos.backend.service;

import com.kalos.backend.entity.CryptoNetwork;

/**
 * Port (architecture hexagonale) vers le fournisseur d'adresses de dépôt blockchain.
 * TransactionService ne dépend que de cette abstraction — jamais d'un SDK externe concret.
 * L'implémentation réelle basée sur Tatum/Bitquery arrive à l'Étape 6 (package `client`).
 */
public interface DepositAddressAllocationService {

    String allocateDepositAddress(CryptoNetwork cryptoNetwork);
}
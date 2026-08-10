package com.kalos.backend.service.impl;

import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.service.DepositAddressAllocationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Implémentation PROVISOIRE : génère une adresse simulée mais correctement formée et unique,
 * pour permettre au reste du système (persistance, DTOs, tests) de fonctionner dès maintenant.
 * Sera remplacée à l'Étape 6 par un appel réel à l'API Tatum (adresse dédiée ou attribution
 * depuis un pool HD wallet surveillé on-chain). Ne PAS utiliser en production.
 */
@Service
@Slf4j
public class ProvisionalDepositAddressAllocationServiceImpl implements DepositAddressAllocationService {

    private static final SecureRandom RANDOM = new SecureRandom();

    @Override
    public String allocateDepositAddress(CryptoNetwork cryptoNetwork) {
        log.warn("Allocation d'adresse PROVISOIRE pour {} — à remplacer par l'intégration Tatum (Étape 6)",
                cryptoNetwork.getNetworkCode());

        String prefix = switch (cryptoNetwork.getNetworkCode()) {
            case USDT_TRC20 -> "T";
            case USDT_BEP20 -> "0x";
        };

        byte[] randomBytes = new byte[20];
        RANDOM.nextBytes(randomBytes);
        return prefix + HexFormat.of().formatHex(randomBytes);
    }
}
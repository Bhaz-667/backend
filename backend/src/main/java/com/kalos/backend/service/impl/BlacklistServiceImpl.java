package com.kalos.backend.service.impl;

import com.kalos.backend.enums.BlacklistEntityType;
import com.kalos.backend.exception.BlacklistedEntityException;
import com.kalos.backend.repository.BlacklistedAddressRepository;
import com.kalos.backend.service.BlacklistService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class BlacklistServiceImpl implements BlacklistService {

    private final BlacklistedAddressRepository blacklistedAddressRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean isBlacklisted(BlacklistEntityType entityType, String value) {
        return blacklistedAddressRepository.existsByEntityTypeAndValueAndIsActiveTrue(entityType, value);
    }

    @Override
    public void assertWalletAddressAllowed(String walletAddress) {
        assertAllowed(BlacklistEntityType.WALLET_ADDRESS, walletAddress);
    }

    @Override
    public void assertPhoneNumberAllowed(String phoneNumber) {
        assertAllowed(BlacklistEntityType.PHONE_NUMBER, phoneNumber);
    }

    @Override
    public void assertIpAddressAllowed(String ipAddress) {
        if (ipAddress == null || ipAddress.isBlank()) {
            return;
        }
        assertAllowed(BlacklistEntityType.IP_ADDRESS, ipAddress);
    }

    private void assertAllowed(BlacklistEntityType entityType, String value) {
        if (isBlacklisted(entityType, value)) {
            // Message volontairement générique côté utilisateur : ne jamais confirmer
            // explicitement qu'une valeur est en liste noire (évite le fingerprinting anti-fraude).
            log.warn("Opération bloquée : entité {} en liste noire", entityType);
            throw new BlacklistedEntityException(
                    "Cette opération ne peut pas être traitée. Contactez le support si vous pensez qu'il s'agit d'une erreur.");
        }
    }
}
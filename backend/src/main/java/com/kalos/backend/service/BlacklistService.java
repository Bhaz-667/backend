package com.kalos.backend.service;

import com.kalos.backend.enums.BlacklistEntityType;

public interface BlacklistService {

    boolean isBlacklisted(BlacklistEntityType entityType, String value);

    /** Lève BlacklistedEntityException si l'adresse wallet est bloquée. */
    void assertWalletAddressAllowed(String walletAddress);

    /** Lève BlacklistedEntityException si le numéro Mobile Money est bloqué. */
    void assertPhoneNumberAllowed(String phoneNumber);

    /** Lève BlacklistedEntityException si l'IP est bloquée. Tolère une IP absente (appel interne). */
    void assertIpAddressAllowed(String ipAddress);
}
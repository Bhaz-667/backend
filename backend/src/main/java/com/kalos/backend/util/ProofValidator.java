package com.kalos.backend.util;

import java.util.regex.Pattern;

/** Formats des preuves saisies par un administrateur. Un format valide ne prouve pas l'existence : l'opérateur reste responsable. */
public final class ProofValidator {

    private static final Pattern PROVIDER_REFERENCE = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9_.:\\-]{3,99}$");
    private static final Pattern TRON_TX_HASH = Pattern.compile("^[0-9a-fA-F]{64}$");
    private static final Pattern BSC_TX_HASH = Pattern.compile("^0x[0-9a-fA-F]{64}$");

    private ProofValidator() {
    }

    public static boolean isValidProviderReference(String value) {
        return value != null && PROVIDER_REFERENCE.matcher(value).matches();
    }

    /** @param networkCode USDT_TRC20 (64 hexadécimaux) ou USDT_BEP20 (0x + 64 hexadécimaux) */
    public static boolean isValidTxHash(String networkCode, String hash) {
        if (networkCode == null || hash == null) {
            return false;
        }
        return switch (networkCode) {
            case "USDT_TRC20" -> TRON_TX_HASH.matcher(hash).matches();
            case "USDT_BEP20" -> BSC_TX_HASH.matcher(hash).matches();
            default -> false;
        };
    }
}
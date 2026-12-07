package com.kalos.backend.client.paydunya;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

public final class PayDunyaHashUtil {

    private PayDunyaHashUtil() {
    }

    /** Compare, en temps constant, le hash reçu au SHA-512 hexadécimal de la clé maître. */
    public static boolean matchesMasterKey(String receivedHash, String masterKey) {
        if (receivedHash == null || receivedHash.isBlank() || masterKey == null || masterKey.isBlank()) {
            return false;
        }
        try {
            byte[] expected = HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-512").digest(masterKey.getBytes(StandardCharsets.UTF_8))
            ).getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(expected, receivedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 indisponible", e);
        }
    }
}
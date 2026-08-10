package com.kalos.backend.util;

import java.security.SecureRandom;

/**
 * Génère la référence lisible communiquée à l'utilisateur (ex: KAL-7XJ9K2QM).
 * Alphabet volontairement privé des caractères ambigus à l'oral/à l'écrit (0/O, 1/I)
 * pour limiter les erreurs de saisie côté support client.
 */
public final class TransactionReferenceGenerator {

    private static final String PREFIX = "KAL-";
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int SUFFIX_LENGTH = 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TransactionReferenceGenerator() {
    }

    public static String generate() {
        StringBuilder sb = new StringBuilder(PREFIX);
        for (int i = 0; i < SUFFIX_LENGTH; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
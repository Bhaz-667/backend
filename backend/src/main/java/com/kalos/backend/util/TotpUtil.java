package com.kalos.backend.util;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URLEncoder;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * TOTP conforme RFC 6238 (HMAC-SHA1, pas de 30 s, 6 chiffres) : compatible Google Authenticator, Authy, 1Password.
 * Pur, sans dépendance Spring.
 */
public final class TotpUtil {

    public static final int STEP_SECONDS = 30;
    public static final int DIGITS = 6;
    private static final int SECRET_BYTES = 20;
    private static final SecureRandom RANDOM = new SecureRandom();

    private TotpUtil() {
    }

    /** Nouveau secret aléatoire (160 bits), encodé en Base32. */
    public static String generateSecret() {
        byte[] bytes = new byte[SECRET_BYTES];
        RANDOM.nextBytes(bytes);
        return Base32.encode(bytes);
    }

    /** Pas de temps courant pour l'instant donné. */
    public static long stepAt(long epochMillis) {
        return Math.floorDiv(epochMillis / 1000, (long) STEP_SECONDS);
    }

    /**
     * Vérifie un code avec une tolérance de +/- window pas (dérive d'horloge).
     * @return le pas de temps qui correspond, ou -1 si le code est invalide. Le pas retourné permet à l'appelant de
     *         refuser le rejeu d'un code déjà utilisé (pas <= dernier pas accepté).
     */
    public static long verify(String base32Secret, String code, long epochMillis, int window) {
        if (code == null || !code.matches("\\d{" + DIGITS + "}")) {
            return -1;
        }
        byte[] key = Base32.decode(base32Secret);
        long current = stepAt(epochMillis);
        long matched = -1;
        // Pas d'arrêt anticipé : le temps de traitement ne dépend pas de la position du code valide.
        for (long step = current - window; step <= current + window; step++) {
            String expected = codeAt(key, step);
            if (MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), code.getBytes(StandardCharsets.UTF_8))) {
                matched = step;
            }
        }
        return matched;
    }

    public static String codeAt(byte[] key, long step) {
        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));
            byte[] hash = mac.doFinal(ByteBuffer.allocate(8).putLong(step).array());
            int offset = hash[hash.length - 1] & 0x0F;
            int binary = ((hash[offset] & 0x7F) << 24) | ((hash[offset + 1] & 0xFF) << 16)
                    | ((hash[offset + 2] & 0xFF) << 8) | (hash[offset + 3] & 0xFF);
            int otp = binary % (int) Math.pow(10, DIGITS);
            return String.format("%0" + DIGITS + "d", otp);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA1 indisponible", e);
        }
    }

    /** URI otpauth:// à encoder en QR code par le front d'administration. */
    public static String buildOtpAuthUri(String issuer, String account, String base32Secret) {
        String label = URLEncoder.encode(issuer + ":" + account, StandardCharsets.UTF_8).replace("+", "%20");
        return "otpauth://totp/" + label + "?secret=" + base32Secret
                + "&issuer=" + URLEncoder.encode(issuer, StandardCharsets.UTF_8).replace("+", "%20")
                + "&algorithm=SHA1&digits=" + DIGITS + "&period=" + STEP_SECONDS;
    }
}
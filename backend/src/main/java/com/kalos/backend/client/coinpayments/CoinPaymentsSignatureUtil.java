package com.kalos.backend.client.coinpayments;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

/**
 * CoinPayments signe chaque requête sortante en HMAC-SHA512 du corps brut (form-urlencoded),
 * et signe de la même façon chaque notification IPN entrante avec le secret IPN dédié.
 * La comparaison de signature à la vérification se fait en temps constant (MessageDigest.isEqual)
 * pour ne pas exposer de canal auxiliaire de timing.
 */
public final class CoinPaymentsSignatureUtil {

    private static final String HMAC_ALGORITHM = "HmacSHA512";

    private CoinPaymentsSignatureUtil() {
    }

    public static String sign(String rawBody, String secretKey) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secretKey.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM));
            byte[] hash = mac.doFinal(rawBody.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Erreur de calcul de la signature HMAC-SHA512 CoinPayments", e);
        }
    }

    public static boolean verify(String rawBody, String receivedHmacHex, String secretKey) {
        if (receivedHmacHex == null || receivedHmacHex.isBlank()) {
            return false;
        }
        String computed = sign(rawBody, secretKey);
        return MessageDigest.isEqual(
                computed.toLowerCase().getBytes(StandardCharsets.UTF_8),
                receivedHmacHex.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
    }
}
package com.kalos.backend.util;

import com.kalos.backend.enums.CryptoNetworkCode;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.regex.Pattern;

/**
 * Validation d'une adresse de réception USDT. Une adresse erronée fait perdre les fonds de façon
 * irréversible : on contrôle donc plus que le format.
 *  - TRC20 : Base58Check complet (préfixe 0x41, 25 octets, somme de contrôle double SHA-256).
 *  - BEP20 : format 0x + 40 hexadécimaux, adresse nulle refusée. La somme de contrôle EIP-55
 *    (Keccak-256, absent du JDK) n'est PAS vérifiée : limite documentée.
 *  - LTCT (testnet) : autorisé uniquement lorsque allowLtctTestnet vaut true (profil mock-mm).
 */
public final class CryptoAddressValidator {

    private static final String BASE58_ALPHABET = "123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz";
    private static final BigInteger BASE = BigInteger.valueOf(58);
    private static final Pattern BEP20_PATTERN = Pattern.compile("^0x[0-9a-fA-F]{40}$");
    private static final Pattern BEP20_ZERO = Pattern.compile("^0x0{40}$");
    private static final Pattern LTCT_PATTERN = Pattern.compile(
            "^(?:[mnQ2][1-9A-HJ-NP-Za-km-z]{25,34}|tltc1[0-9a-zA-Z]{25,90})$"
    );
    private static final int TRON_PREFIX = 0x41;
    private static final int TRON_DECODED_LENGTH = 25;

    private CryptoAddressValidator() {
    }

    public static boolean isValid(CryptoNetworkCode network, String address) {
        return isValid(network, address, false);
    }

    public static boolean isValid(CryptoNetworkCode network, String address, boolean allowLtctTestnet) {
        if (network == null || address == null) {
            return false;
        }
        String candidate = address.trim();
        if (!candidate.equals(address)) {
            return false; // pas de correction silencieuse d'une adresse saisie
        }
        if (allowLtctTestnet && LTCT_PATTERN.matcher(candidate).matches()) {
            return true;
        }
        return switch (network) {
            case USDT_TRC20 -> isValidTron(candidate);
            case USDT_BEP20 -> BEP20_PATTERN.matcher(candidate).matches() && !BEP20_ZERO.matcher(candidate).matches();
        };
    }

    private static boolean isValidTron(String address) {
        if (address.length() != 34 || address.charAt(0) != 'T') {
            return false;
        }
        byte[] decoded = decodeBase58(address);
        if (decoded == null || decoded.length != TRON_DECODED_LENGTH || (decoded[0] & 0xFF) != TRON_PREFIX) {
            return false;
        }
        byte[] payload = Arrays.copyOfRange(decoded, 0, 21);
        byte[] checksum = Arrays.copyOfRange(decoded, 21, 25);
        byte[] expected = Arrays.copyOfRange(doubleSha256(payload), 0, 4);
        return MessageDigest.isEqual(checksum, expected);
    }

    private static byte[] decodeBase58(String input) {
        BigInteger value = BigInteger.ZERO;
        for (char c : input.toCharArray()) {
            int digit = BASE58_ALPHABET.indexOf(c);
            if (digit < 0) {
                return null;
            }
            value = value.multiply(BASE).add(BigInteger.valueOf(digit));
        }
        byte[] raw = value.toByteArray();
        // Retire l'octet de signe éventuel, puis restaure les zéros de tête ('1' en Base58).
        int start = (raw.length > 1 && raw[0] == 0) ? 1 : 0;
        int leadingZeros = 0;
        while (leadingZeros < input.length() && input.charAt(leadingZeros) == '1') {
            leadingZeros++;
        }
        byte[] body = Arrays.copyOfRange(raw, start, raw.length);
        byte[] result = new byte[leadingZeros + body.length];
        System.arraycopy(body, 0, result, leadingZeros, body.length);
        return result;
    }

    private static byte[] doubleSha256(byte[] data) {
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            return sha.digest(sha.digest(data));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }
}
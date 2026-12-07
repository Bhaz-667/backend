package com.kalos.backend.util;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * Liste blanche stricte des paramètres administrables et leurs règles. Pur : aucune dépendance Spring.
 * Toute clé absente de {@link #DEFINITIONS} est refusée (jamais exposée, jamais modifiable).
 */
public final class ConfigRules {

    public enum ValueType { INTEGER, DECIMAL, BOOLEAN }

    public record Definition(String key, ValueType type, BigDecimal min, BigDecimal max, String unit, String description) {
    }

    public record Result(boolean valid, String normalizedValue, String errorCode, String message) {
        static Result ok(String v) { return new Result(true, v, null, null); }
        static Result error(String code, String msg) { return new Result(false, null, code, msg); }
    }

    public static final String MIN_AMOUNT = "TRANSACTION_MIN_AMOUNT_FCFA";
    public static final String MAX_AMOUNT = "TRANSACTION_MAX_AMOUNT_FCFA";
    public static final String COMMISSION = "COMMISSION_RATE_PERCENT";
    public static final String DEPOSIT_TIMEOUT = "DEPOSIT_TIMEOUT_MINUTES";
    public static final String MM_TIMEOUT = "MM_PAYMENT_TIMEOUT_MINUTES";
    public static final String DEDUCT_FEE = "MM_TO_CRYPTO_DEDUCT_NETWORK_FEE";
    public static final String UNDERPAYMENT = "DEPOSIT_UNDERPAYMENT_TOLERANCE_USDT";
    public static final String RECONCILE_MIN = "PAYMENT_PROCESSING_RECONCILIATION_THRESHOLD_MINUTES";
    public static final String HARD_FAIL_MIN = "PAYMENT_PROCESSING_HARD_FAILURE_THRESHOLD_MINUTES";
    public static final String IDEMPOTENCY_TTL = "IDEMPOTENCY_KEY_TTL_HOURS";
    public static final String RATE_MAX_AGE = "EXCHANGE_RATE_MAX_AGE_DAYS";

    private static final Pattern INTEGER = Pattern.compile("^[0-9]{1,9}$");
    private static final Pattern DECIMAL = Pattern.compile("^[0-9]{1,9}(\\.[0-9]{1,6})?$");

    public static final Map<String, Definition> DEFINITIONS = build();

    private ConfigRules() {
    }

    private static Map<String, Definition> build() {
        Map<String, Definition> m = new LinkedHashMap<>();
        add(m, MIN_AMOUNT, ValueType.INTEGER, 100, null, "FCFA", "Montant brut minimal d'une transaction");
        add(m, MAX_AMOUNT, ValueType.INTEGER, 100, null, "FCFA", "Montant brut maximal d'une transaction");
        add(m, COMMISSION, ValueType.DECIMAL, 0, 20, "%", "Taux de commission en pourcentage (1 = 1 %)");
        add(m, DEPOSIT_TIMEOUT, ValueType.INTEGER, 5, 1440, "minutes", "Délai d'attente d'un dépôt USDT");
        add(m, MM_TIMEOUT, ValueType.INTEGER, 5, 1440, "minutes", "Délai d'attente d'un paiement Mobile Money");
        add(m, DEDUCT_FEE, ValueType.BOOLEAN, null, null, null, "Déduire les frais réseau du montant crypto envoyé (Flux 2)");
        add(m, UNDERPAYMENT, ValueType.DECIMAL, 0, 10, "USDT", "Tolérance de sous-paiement d'un dépôt");
        add(m, RECONCILE_MIN, ValueType.INTEGER, 1, 1440, "minutes", "Seuil avant réconciliation d'un paiement en cours");
        add(m, HARD_FAIL_MIN, ValueType.INTEGER, 1, 10080, "minutes", "Seuil d'échec définitif d'un paiement en cours");
        add(m, IDEMPOTENCY_TTL, ValueType.INTEGER, 1, 168, "heures", "Durée de conservation des clés d'idempotence");
        add(m, RATE_MAX_AGE, ValueType.INTEGER, 1, 30, "jours", "Âge maximal du taux USD/XOF avant refus (503)");
        return java.util.Collections.unmodifiableMap(m);
    }

    private static void add(Map<String, Definition> m, String key, ValueType t, Integer min, Integer max, String unit, String desc) {
        m.put(key, new Definition(key, t, min == null ? null : BigDecimal.valueOf(min),
            max == null ? null : BigDecimal.valueOf(max), unit, desc));
    }

    public static Optional<Definition> definition(String key) {
        return Optional.ofNullable(key == null ? null : DEFINITIONS.get(key));
    }

    /** @param currentValue valeurs actuelles (clé -> valeur) pour les règles croisées ; null si la clé n'est pas configurée */
    public static Result validate(String key, String rawValue, Function<String, String> currentValue) {
        Definition def = key == null ? null : DEFINITIONS.get(key);
        if (def == null) {
            return Result.error("CONFIG_KEY_NOT_ALLOWED", "Cette clé n'est pas administrable.");
        }
        if (rawValue == null || rawValue.isBlank()) {
            return Result.error("CONFIG_VALUE_REQUIRED", "Une valeur est obligatoire.");
        }
        String raw = rawValue.trim();
        switch (def.type()) {
            case BOOLEAN -> {
                if (!raw.equalsIgnoreCase("true") && !raw.equalsIgnoreCase("false")) {
                    return Result.error("CONFIG_VALUE_INVALID", "Valeur booléenne attendue : true ou false.");
                }
                return Result.ok(raw.toLowerCase());
            }
            case INTEGER -> {
                if (!INTEGER.matcher(raw).matches()) {
                    return Result.error("CONFIG_VALUE_INVALID", "Entier positif attendu, sans signe, décimale ni espace.");
                }
                return checkBounds(def, new BigDecimal(new BigInteger(raw)), key, currentValue);
            }
            default -> {
                if (!DECIMAL.matcher(raw).matches()) {
                    return Result.error("CONFIG_VALUE_INVALID", "Décimal positif attendu (6 décimales maximum).");
                }
                return checkBounds(def, new BigDecimal(raw), key, currentValue);
            }
        }
    }

    private static Result checkBounds(Definition def, BigDecimal value, String key, Function<String, String> current) {
        if (def.min() != null && value.compareTo(def.min()) < 0) {
            return Result.error("CONFIG_OUT_OF_BOUNDS", "Valeur inférieure au minimum autorisé (" + def.min().toPlainString() + ").");
        }
        if (def.max() != null && value.compareTo(def.max()) > 0) {
            return Result.error("CONFIG_OUT_OF_BOUNDS", "Valeur supérieure au maximum autorisé (" + def.max().toPlainString() + ").");
        }
        BigDecimal other;
        switch (key) {
            case MIN_AMOUNT -> {
                other = num(current, MAX_AMOUNT);
                if (other != null && value.compareTo(other) > 0) {
                    return Result.error("CONFIG_INCONSISTENT", "Le minimum ne peut pas dépasser le maximum actuel (" + other.toPlainString() + ").");
                }
            }
            case MAX_AMOUNT -> {
                other = num(current, MIN_AMOUNT);
                if (other != null && value.compareTo(other) < 0) {
                    return Result.error("CONFIG_INCONSISTENT", "Le maximum ne peut pas être inférieur au minimum actuel (" + other.toPlainString() + ").");
                }
            }
            case RECONCILE_MIN -> {
                other = num(current, HARD_FAIL_MIN);
                if (other != null && value.compareTo(other) > 0) {
                    return Result.error("CONFIG_INCONSISTENT", "Le seuil de réconciliation ne peut pas dépasser le seuil d'échec définitif actuel (" + other.toPlainString() + ").");
                }
            }
            case HARD_FAIL_MIN -> {
                other = num(current, RECONCILE_MIN);
                if (other != null && value.compareTo(other) < 0) {
                    return Result.error("CONFIG_INCONSISTENT", "Le seuil d'échec définitif ne peut pas être inférieur au seuil de réconciliation actuel (" + other.toPlainString() + ").");
                }
            }
            default -> { }
        }
        return Result.ok(def.type() == ValueType.INTEGER ? value.toBigInteger().toString() : value.stripTrailingZeros().toPlainString());
    }

    /** Égalité de valeur selon le type (500 = 500.0, TRUE = true) : évite une écriture et une trace sans changement réel. */
    public static boolean sameValue(String key, String a, String b) {
        Definition def = DEFINITIONS.get(key);
        if (def == null || a == null || b == null) {
            return false;
        }
        try {
            return def.type() == ValueType.BOOLEAN
                ? a.trim().equalsIgnoreCase(b.trim())
                : new BigDecimal(a.trim()).compareTo(new BigDecimal(b.trim())) == 0;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private static BigDecimal num(Function<String, String> current, String key) {
        String v = current.apply(key);
        try {
            return v == null ? null : new BigDecimal(v.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
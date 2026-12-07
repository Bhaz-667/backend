package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigRulesTest {

    private final Map<String, String> current = new HashMap<>(Map.of(
        ConfigRules.MIN_AMOUNT, "1000", ConfigRules.MAX_AMOUNT, "200000",
        ConfigRules.RECONCILE_MIN, "10", ConfigRules.HARD_FAIL_MIN, "60"));

    private ConfigRules.Result validate(String key, String value) {
        return ConfigRules.validate(key, value, current::get);
    }

    @Test
    void keys_outside_the_whitelist_are_refused_including_dotted_legacy_names_and_secrets() {
        for (String key : new String[]{"SOME_SECRET", "COINPAYMENTS_PRIVATE_KEY", "transaction.min_amount_fcfa", "commission.rate", null}) {
            assertThat(validate(key, "1").errorCode()).as(String.valueOf(key)).isEqualTo("CONFIG_KEY_NOT_ALLOWED");
        }
        assertThat(ConfigRules.DEFINITIONS).hasSize(11);
    }

    @Test
    void values_out_of_bounds_are_refused() {
        assertThat(validate(ConfigRules.MIN_AMOUNT, "99").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.DEPOSIT_TIMEOUT, "4").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.DEPOSIT_TIMEOUT, "1441").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.COMMISSION, "20.01").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.UNDERPAYMENT, "10.01").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.IDEMPOTENCY_TTL, "169").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
        assertThat(validate(ConfigRules.RATE_MAX_AGE, "31").errorCode()).isEqualTo("CONFIG_OUT_OF_BOUNDS");
    }

    @Test
    void commission_is_a_percentage_so_the_current_one_percent_is_valid() {
        assertThat(validate(ConfigRules.COMMISSION, "1").valid()).isTrue();
        assertThat(validate(ConfigRules.COMMISSION, "1.50").normalizedValue()).isEqualTo("1.5");
    }

    @Test
    void min_may_not_exceed_max_and_max_may_not_fall_below_min() {
        assertThat(validate(ConfigRules.MIN_AMOUNT, "300000").errorCode()).isEqualTo("CONFIG_INCONSISTENT");
        assertThat(validate(ConfigRules.MIN_AMOUNT, "200000").valid()).isTrue();
        assertThat(validate(ConfigRules.MAX_AMOUNT, "500").errorCode()).isEqualTo("CONFIG_INCONSISTENT");
    }

    @Test
    void hard_failure_threshold_may_not_fall_below_the_reconciliation_threshold_and_vice_versa() {
        assertThat(validate(ConfigRules.HARD_FAIL_MIN, "9").errorCode()).isEqualTo("CONFIG_INCONSISTENT");
        assertThat(validate(ConfigRules.HARD_FAIL_MIN, "10").valid()).isTrue();
        assertThat(validate(ConfigRules.RECONCILE_MIN, "61").errorCode()).isEqualTo("CONFIG_INCONSISTENT");
        assertThat(validate(ConfigRules.RECONCILE_MIN, "60").valid()).isTrue();
    }

    @Test
    void malformed_numbers_and_booleans_are_refused() {
        assertThat(validate(ConfigRules.MAX_AMOUNT, "1000.5").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.MAX_AMOUNT, "1 000").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.MAX_AMOUNT, "1e5").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.DEPOSIT_TIMEOUT, "-5").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.DEPOSIT_TIMEOUT, "99999999999999").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.UNDERPAYMENT, "0.1234567").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.DEDUCT_FEE, "yes").errorCode()).isEqualTo("CONFIG_VALUE_INVALID");
        assertThat(validate(ConfigRules.DEDUCT_FEE, "TRUE").normalizedValue()).isEqualTo("true");
        assertThat(validate(ConfigRules.MIN_AMOUNT, " ").errorCode()).isEqualTo("CONFIG_VALUE_REQUIRED");
    }

    @Test
    void same_value_ignores_formatting_differences() {
        assertThat(ConfigRules.sameValue(ConfigRules.MIN_AMOUNT, "500", "500.0")).isTrue();
        assertThat(ConfigRules.sameValue(ConfigRules.DEDUCT_FEE, "TRUE", "true")).isTrue();
        assertThat(ConfigRules.sameValue(ConfigRules.DEDUCT_FEE, "true", "false")).isFalse();
        assertThat(ConfigRules.sameValue(ConfigRules.MIN_AMOUNT, "abc", "1")).isFalse();
    }
}
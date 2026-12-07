package com.kalos.backend.util;

import com.kalos.backend.enums.LiquidityStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LiquidityCalculatorTest {

    private static BigDecimal d(String s) { return new BigDecimal(s); }

    @Test
    void normal_case_is_ok_and_not_critical() {
        var a = LiquidityCalculator.assess(d("500"), d("100"), d("50"));
        assertThat(a.status()).isEqualTo(LiquidityStatus.OK);
        assertThat(a.criticalAlert()).isFalse();
        assertThat(a.headroom()).isEqualByComparingTo("400");
        assertThat(a.shortfall()).isEqualByComparingTo("0");
    }

    @Test
    void balance_below_commitments_is_insufficient_and_critical_even_when_also_below_threshold() {
        var a = LiquidityCalculator.assess(d("20"), d("100"), d("50"));
        assertThat(a.status()).isEqualTo(LiquidityStatus.INSUFFICIENT);
        assertThat(a.criticalAlert()).isTrue();
        assertThat(a.shortfall()).isEqualByComparingTo("80");
    }

    @Test
    void balance_covering_commitments_but_below_safety_threshold_is_critical() {
        var a = LiquidityCalculator.assess(d("30"), d("0"), d("50"));
        assertThat(a.status()).isEqualTo(LiquidityStatus.BELOW_SAFETY_THRESHOLD);
        assertThat(a.criticalAlert()).isTrue();
    }

    @Test
    void unavailable_provider_is_unknown_never_a_zero_balance() {
        var a = LiquidityCalculator.assess(null, d("100"), d("50"));
        assertThat(a.status()).isEqualTo(LiquidityStatus.UNKNOWN);
        assertThat(a.criticalAlert()).isFalse();
        assertThat(a.balance()).isNull();
        assertThat(a.headroom()).isNull();
    }

    @Test
    void invalid_inputs_are_rejected() {
        assertThatThrownBy(() -> LiquidityCalculator.assess(d("1"), d("-1"), d("0"))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LiquidityCalculator.assess(d("1"), null, d("0"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void a_network_shortfall_is_not_hidden_by_a_sufficient_global_balance() {
        Map<String, BigDecimal> balances = new HashMap<>(Map.of("USDT_TRC20", d("1000"), "USDT_BEP20", d("10")));
        Map<String, BigDecimal> commitments = new HashMap<>(Map.of("USDT_TRC20", d("100"), "USDT_BEP20", d("200")));
        var report = LiquidityCalculator.assessUsdt(balances, commitments, d("300"), d("50"));

        assertThat(report.global().status()).isEqualTo(LiquidityStatus.OK);
        assertThat(report.perNetwork().get("USDT_BEP20").status()).isEqualTo(LiquidityStatus.INSUFFICIENT);
        assertThat(report.criticalAlert()).isTrue();
    }

    @Test
    void an_unavailable_network_makes_the_global_unknown_without_raising_a_critical_alert() {
        Map<String, BigDecimal> balances = new HashMap<>();
        balances.put("USDT_TRC20", d("1000"));
        balances.put("USDT_BEP20", null);
        var report = LiquidityCalculator.assessUsdt(balances, Map.of("USDT_TRC20", d("100")), d("100"), d("50"));

        assertThat(report.global().status()).isEqualTo(LiquidityStatus.UNKNOWN);
        assertThat(report.perNetwork().get("USDT_BEP20").status()).isEqualTo(LiquidityStatus.UNKNOWN);
        assertThat(report.criticalAlert()).isFalse();
    }

    @Test
    void commitments_without_a_network_still_count_in_the_global_total() {
        Map<String, BigDecimal> balances = Map.of("USDT_TRC20", d("1000"), "USDT_BEP20", d("1000"));
        var report = LiquidityCalculator.assessUsdt(balances, Map.of(), d("5000"), d("50"));
        assertThat(report.global().status()).isEqualTo(LiquidityStatus.INSUFFICIENT);
        assertThat(report.criticalAlert()).isTrue();
    }
}
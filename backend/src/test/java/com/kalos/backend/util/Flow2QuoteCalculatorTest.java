package com.kalos.backend.util;

import com.kalos.backend.exception.TransactionAmountTooLowException;
import com.kalos.backend.util.Flow2QuoteCalculator.Flow2Quote;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Flow2QuoteCalculatorTest {

    private static final BigDecimal RATE = new BigDecimal("610");
    private static final BigDecimal ONE_PERCENT = BigDecimal.ONE;

    @Test
    void commission_is_one_percent_of_gross_usdt_without_fee() {
        Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal("10000"), RATE, ONE_PERCENT, new BigDecimal("1"), false);
        assertThat(q.grossUsdt()).isEqualByComparingTo("16.393443");
        assertThat(q.commissionUsdt()).isEqualByComparingTo("0.163934");
        assertThat(q.networkFeeUsdt()).isEqualByComparingTo("0");
        assertThat(q.netUsdt()).isEqualByComparingTo("16.229509");
    }

    @Test
    void small_amount_keeps_full_usdt_precision() {
        Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal("150"), RATE, ONE_PERCENT, BigDecimal.ZERO, false);
        assertThat(q.grossUsdt()).isEqualByComparingTo("0.245902");
        assertThat(q.commissionUsdt()).isEqualByComparingTo("0.002459");
        assertThat(q.netUsdt()).isEqualByComparingTo("0.243443");
    }

    @Test
    void commission_in_fcfa_is_an_integer_rounded_half_up() {
        Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal("150"), RATE, ONE_PERCENT, BigDecimal.ZERO, false);
        assertThat(q.commissionFcfa()).isEqualByComparingTo("2");
        assertThat(q.commissionFcfa().scale()).isZero();

        Flow2Quote q2 = Flow2QuoteCalculator.compute(new BigDecimal("100"), RATE, ONE_PERCENT, BigDecimal.ZERO, false);
        assertThat(q2.commissionFcfa()).isEqualByComparingTo("1");
    }

    @Test
    void network_fee_is_deducted_from_net_when_enabled() {
        Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal("200000"), RATE, ONE_PERCENT, new BigDecimal("1"), true);
        assertThat(q.grossUsdt()).isEqualByComparingTo("327.868852");
        assertThat(q.commissionUsdt()).isEqualByComparingTo("3.278689");
        assertThat(q.networkFeeUsdt()).isEqualByComparingTo("1");
        assertThat(q.netUsdt()).isEqualByComparingTo("323.590163");
    }

    @Test
    void gross_always_equals_net_plus_commission_plus_fee() {
        for (String amount : new String[]{"500", "501", "999", "12345", "77777", "200000"}) {
            Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal(amount), RATE, ONE_PERCENT, new BigDecimal("0.5"), true);
            assertThat(q.netUsdt().add(q.commissionUsdt()).add(q.networkFeeUsdt()))
                    .as("invariant pour %s FCFA", amount)
                    .isEqualByComparingTo(q.grossUsdt());
        }
    }

    @Test
    void amount_too_low_to_cover_fee_is_rejected() {
        assertThatThrownBy(() -> Flow2QuoteCalculator.compute(new BigDecimal("100"), RATE, ONE_PERCENT, new BigDecimal("1"), true))
                .isInstanceOf(TransactionAmountTooLowException.class)
                .hasMessageContaining("trop faible");
    }

    @Test
    void same_amount_passes_when_fee_is_not_deducted() {
        Flow2Quote q = Flow2QuoteCalculator.compute(new BigDecimal("100"), RATE, ONE_PERCENT, new BigDecimal("1"), false);
        assertThat(q.netUsdt()).isEqualByComparingTo("0.162295");
    }
}
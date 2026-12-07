package com.kalos.backend.enums;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.kalos.backend.enums.TransactionStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class TransactionStatusTest {

    @Test
    void flow2_nominal_path_is_allowed_step_by_step() {
        List<TransactionStatus> path = List.of(PENDING, AWAITING_MOBILE_MONEY_PAYMENT, MOBILE_MONEY_PAYMENT_DETECTED,
                MOBILE_MONEY_PAYMENT_CONFIRMED, CRYPTO_PAYOUT_PROCESSING, COMPLETED);
        for (int i = 0; i < path.size() - 1; i++) {
            assertThat(path.get(i).canTransitionTo(path.get(i + 1)))
                    .as("%s -> %s", path.get(i), path.get(i + 1)).isTrue();
        }
    }

    @Test
    void flow2_may_skip_detected_when_confirmation_arrives_first() {
        assertThat(AWAITING_MOBILE_MONEY_PAYMENT.canTransitionTo(MOBILE_MONEY_PAYMENT_CONFIRMED)).isTrue();
    }

    @Test
    void flow1_nominal_path_is_unchanged() {
        List<TransactionStatus> path = List.of(PENDING, AWAITING_DEPOSIT, DEPOSIT_DETECTED, DEPOSIT_CONFIRMED,
                PAYMENT_PROCESSING, COMPLETED);
        for (int i = 0; i < path.size() - 1; i++) {
            assertThat(path.get(i).canTransitionTo(path.get(i + 1))).isTrue();
        }
    }

    @Test
    void flows_cannot_cross() {
        assertThat(AWAITING_DEPOSIT.canTransitionTo(MOBILE_MONEY_PAYMENT_CONFIRMED)).isFalse();
        assertThat(AWAITING_MOBILE_MONEY_PAYMENT.canTransitionTo(DEPOSIT_CONFIRMED)).isFalse();
        assertThat(CRYPTO_PAYOUT_PROCESSING.canTransitionTo(PAYMENT_PROCESSING)).isFalse();
    }

    @Test
    void failure_after_confirmed_collection_is_refunded_never_failed() {
        assertThat(MOBILE_MONEY_PAYMENT_CONFIRMED.canTransitionTo(REFUNDED)).isTrue();
        assertThat(CRYPTO_PAYOUT_PROCESSING.canTransitionTo(REFUNDED)).isTrue();
        assertThat(MOBILE_MONEY_PAYMENT_CONFIRMED.canTransitionTo(FAILED)).isFalse();
        assertThat(CRYPTO_PAYOUT_PROCESSING.canTransitionTo(FAILED)).isFalse();
    }

    @Test
    void crypto_payout_cannot_start_before_collection_is_confirmed() {
        assertThat(AWAITING_MOBILE_MONEY_PAYMENT.canTransitionTo(CRYPTO_PAYOUT_PROCESSING)).isFalse();
        assertThat(MOBILE_MONEY_PAYMENT_DETECTED.canTransitionTo(CRYPTO_PAYOUT_PROCESSING)).isFalse();
    }

    @Test
    void late_payment_on_expired_transaction_becomes_refund_only() {
        assertThat(EXPIRED.canTransitionTo(REFUNDED)).isTrue();
        assertThat(EXPIRED.canTransitionTo(MOBILE_MONEY_PAYMENT_CONFIRMED)).isFalse();
    }

    @Test
    void terminal_states_have_no_exit() {
        for (TransactionStatus target : values()) {
            assertThat(COMPLETED.canTransitionTo(target)).isFalse();
            assertThat(REFUNDED.canTransitionTo(target)).isFalse();
        }
        assertThat(COMPLETED.isTerminal()).isTrue();
        assertThat(REFUNDED.isTerminal()).isTrue();
    }
}
package com.kalos.backend.util;

import com.kalos.backend.enums.RefundState;
import com.kalos.backend.enums.TransactionStatus;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static com.kalos.backend.enums.TransactionStatus.*;
import static org.assertj.core.api.Assertions.assertThat;

class AdminResolutionRulesTest {

    @Test
    void force_complete_only_in_the_payout_phase_of_each_flow() {
        for (TransactionStatus s : TransactionStatus.values()) {
            assertThat(AdminResolutionRules.canForceComplete(false, s)).as("flux1 %s", s).isEqualTo(s == PAYMENT_PROCESSING);
            assertThat(AdminResolutionRules.canForceComplete(true, s)).as("flux2 %s", s).isEqualTo(s == CRYPTO_PAYOUT_PROCESSING);
        }
    }

    @Test
    void force_refund_requires_a_confirmed_inbound_leg_and_never_applies_to_terminal_or_early_states() {
        assertThat(AdminResolutionRules.canForceRefund(false, DEPOSIT_CONFIRMED)).isTrue();
        assertThat(AdminResolutionRules.canForceRefund(false, PAYMENT_PROCESSING)).isTrue();
        assertThat(AdminResolutionRules.canForceRefund(true, MOBILE_MONEY_PAYMENT_CONFIRMED)).isTrue();
        assertThat(AdminResolutionRules.canForceRefund(true, CRYPTO_PAYOUT_PROCESSING)).isTrue();
        assertThat(AdminResolutionRules.canForceRefund(true, PAYMENT_PROCESSING)).isFalse();
        assertThat(AdminResolutionRules.canForceRefund(false, CRYPTO_PAYOUT_PROCESSING)).isFalse();
        for (TransactionStatus s : new TransactionStatus[]{PENDING, AWAITING_DEPOSIT, DEPOSIT_DETECTED,
            AWAITING_MOBILE_MONEY_PAYMENT, MOBILE_MONEY_PAYMENT_DETECTED, COMPLETED, FAILED, EXPIRED, CANCELLED, REFUNDED}) {
            assertThat(AdminResolutionRules.canForceRefund(false, s)).as("flux1 %s", s).isFalse();
            assertThat(AdminResolutionRules.canForceRefund(true, s)).as("flux2 %s", s).isFalse();
        }
    }

    @Test
    void reconciliation_is_blocked_while_an_ambiguous_send_has_no_provider_reference() {
        assertThat(AdminResolutionRules.reconciliationIsQueryOnly(false)).isFalse();
        assertThat(AdminResolutionRules.reconciliationIsQueryOnly(true)).isTrue();
        assertThat(AdminResolutionRules.canReconcile(true, CRYPTO_PAYOUT_PROCESSING)).isTrue();
        assertThat(AdminResolutionRules.canReconcile(false, COMPLETED)).isFalse();
    }

    @Test
    void refund_execution_only_applies_to_an_open_refund() {
        assertThat(AdminResolutionRules.canMarkRefundExecuted(REFUNDED, false)).isTrue();
        assertThat(AdminResolutionRules.canMarkRefundExecuted(REFUNDED, true)).isFalse();
        assertThat(AdminResolutionRules.canMarkRefundExecuted(COMPLETED, false)).isFalse();
        assertThat(AdminResolutionRules.refundState(COMPLETED, false)).isEqualTo(RefundState.NOT_APPLICABLE);
        assertThat(AdminResolutionRules.refundState(REFUNDED, false)).isEqualTo(RefundState.PENDING);
        assertThat(AdminResolutionRules.refundState(REFUNDED, true)).isEqualTo(RefundState.EXECUTED);
    }

    @Test
    void manual_review_is_derived_from_the_ambiguity_marker_or_a_stuck_payout() {
        Instant now = Instant.parse("2026-11-21T12:00:00Z");
        Duration threshold = Duration.ofMinutes(30);
        assertThat(ManualReviewRule.isManualReview(true, CRYPTO_PAYOUT_PROCESSING, true, false, now.minusSeconds(60), now, threshold)).isTrue();
        assertThat(ManualReviewRule.isManualReview(true, CRYPTO_PAYOUT_PROCESSING, true, true, now.minusSeconds(60), now, threshold)).isFalse();
        assertThat(ManualReviewRule.isManualReview(true, CRYPTO_PAYOUT_PROCESSING, true, true, now.minus(Duration.ofMinutes(31)), now, threshold)).isTrue();
        assertThat(ManualReviewRule.isManualReview(false, PAYMENT_PROCESSING, false, true, now.minus(Duration.ofHours(2)), now, threshold)).isTrue();
        assertThat(ManualReviewRule.isManualReview(false, PAYMENT_PROCESSING, false, true, now.minusSeconds(60), now, threshold)).isFalse();
        assertThat(ManualReviewRule.isManualReview(true, COMPLETED, true, false, now.minus(Duration.ofDays(1)), now, threshold)).isFalse();
    }

    @Test
    void proof_formats_are_validated_per_network() {
        String hex = "a".repeat(64);
        assertThat(ProofValidator.isValidTxHash("USDT_TRC20", hex)).isTrue();
        assertThat(ProofValidator.isValidTxHash("USDT_TRC20", "0x" + hex)).isFalse();
        assertThat(ProofValidator.isValidTxHash("USDT_BEP20", "0x" + hex)).isTrue();
        assertThat(ProofValidator.isValidTxHash("USDT_BEP20", hex)).isFalse();
        assertThat(ProofValidator.isValidProviderReference("TM-2026.11:ABC_1")).isTrue();
        assertThat(ProofValidator.isValidProviderReference("ab")).isFalse();
        assertThat(ProofValidator.isValidProviderReference("abcd';--")).isFalse();
    }
}
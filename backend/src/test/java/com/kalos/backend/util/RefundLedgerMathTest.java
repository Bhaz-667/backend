package com.kalos.backend.util;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RefundLedgerMathTest {

    private static LedgerLineDraft line(LedgerEntryType t, LedgerAccountCode a, String cur, String amt) {
        return new LedgerLineDraft(t, a, cur, new BigDecimal(amt));
    }

    @Test
    void flux2_refund_is_settled_in_xof_with_balanced_entries() {
        var debt = RefundLedgerMath.openRefundPayable(
            List.of(line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "50000"))).orElseThrow();
        var drafts = RefundLedgerMath.settlementDrafts(true, debt);

        assertThat(RefundLedgerMath.isBalanced(drafts)).isTrue();
        assertThat(drafts).extracting(LedgerLineDraft::currency).containsOnly("XOF");
        assertThat(drafts.get(0).account()).isEqualTo(LedgerAccountCode.REFUND_PAYABLE);
        assertThat(drafts.get(0).type()).isEqualTo(LedgerEntryType.DEBIT);
        assertThat(drafts.get(1).account()).isEqualTo(LedgerAccountCode.FCFA_PAYOUT);
        assertThat(drafts.get(1).type()).isEqualTo(LedgerEntryType.CREDIT);
    }

    @Test
    void flux1_refund_is_settled_in_usdt_and_never_mixes_currencies() {
        var debt = RefundLedgerMath.openRefundPayable(
            List.of(line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "USDT", "101.250000"))).orElseThrow();
        var drafts = RefundLedgerMath.settlementDrafts(false, debt);

        assertThat(drafts.get(1).account()).isEqualTo(LedgerAccountCode.USDT_HOLDING);
        assertThat(RefundLedgerMath.isBalanced(drafts)).isTrue();
        assertThatThrownBy(() -> RefundLedgerMath.settlementDrafts(true, debt)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void a_settled_debt_cannot_be_settled_twice() {
        var credit = line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "1000");
        var debt = RefundLedgerMath.openRefundPayable(List.of(credit)).orElseThrow();
        List<LedgerLineDraft> all = new ArrayList<>(List.of(credit));
        all.addAll(RefundLedgerMath.settlementDrafts(true, debt));
        assertThat(RefundLedgerMath.openRefundPayable(all)).isEmpty();
    }

    @Test
    void unbalanced_mixed_or_empty_entries_are_rejected() {
        assertThat(RefundLedgerMath.isBalanced(List.of(
            line(LedgerEntryType.DEBIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "100"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.FCFA_PAYOUT, "XOF", "99")))).isFalse();
        assertThat(RefundLedgerMath.isBalanced(List.of(
            line(LedgerEntryType.DEBIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "100"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.USDT_HOLDING, "USDT", "100")))).isFalse();
        assertThat(RefundLedgerMath.isBalanced(List.of(
            line(LedgerEntryType.DEBIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "0"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.FCFA_PAYOUT, "XOF", "0")))).isFalse();
        assertThat(RefundLedgerMath.isBalanced(List.of())).isFalse();
    }

    @Test
    void open_debt_is_the_net_of_credits_and_debits_and_refuses_two_open_currencies() {
        assertThat(RefundLedgerMath.openRefundPayable(List.of(
            line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "1000"),
            line(LedgerEntryType.DEBIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "400"))).orElseThrow().amount())
            .isEqualByComparingTo("600");
        assertThatThrownBy(() -> RefundLedgerMath.openRefundPayable(List.of(
            line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "XOF", "1000"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.REFUND_PAYABLE, "USDT", "2")))).isInstanceOf(IllegalStateException.class);
    }
}
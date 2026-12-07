package com.kalos.backend.util;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class KpiLedgerClassifierTest {

    private static LedgerLineDraft line(LedgerEntryType t, LedgerAccountCode a, String cur, String amt) {
        return new LedgerLineDraft(t, a, cur, new BigDecimal(amt));
    }

    @Test
    void each_currency_lands_in_its_own_buckets_and_nothing_is_mixed() {
        var totals = KpiLedgerClassifier.aggregate(List.of(
            line(LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, "XOF", "50000"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.USDT_HOLDING, "USDT", "80.5"),
            line(LedgerEntryType.DEBIT, LedgerAccountCode.USDT_HOLDING, "USDT", "100"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.FCFA_PAYOUT, "XOF", "49500"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, "XOF", "500"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, "USDT", "1.5"),
            line(LedgerEntryType.DEBIT, LedgerAccountCode.NETWORK_FEE_EXPENSE, "USDT", "1")));

        assertThat(totals.collectedXof()).isEqualByComparingTo("50000");
        assertThat(totals.paidOutXof()).isEqualByComparingTo("49500");
        assertThat(totals.collectedUsdt()).isEqualByComparingTo("100");
        assertThat(totals.paidOutUsdt()).isEqualByComparingTo("80.5");
        assertThat(totals.commissionXof()).isEqualByComparingTo("500");
        assertThat(totals.commissionUsdt()).isEqualByComparingTo("1.5");
        assertThat(totals.skippedLines()).isEqualTo(1);       // les frais réseau ne sont pas un volume
    }

    @Test
    void a_line_whose_currency_does_not_match_its_account_is_ignored_never_converted() {
        var totals = KpiLedgerClassifier.aggregate(List.of(
            line(LedgerEntryType.DEBIT, LedgerAccountCode.USDT_HOLDING, "XOF", "999"),
            line(LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, "USDT", "999"),
            line(LedgerEntryType.CREDIT, LedgerAccountCode.FCFA_PAYOUT, "USDT", "999")));

        assertThat(totals.skippedLines()).isEqualTo(3);
        assertThat(totals.collectedXof()).isZero();
        assertThat(totals.collectedUsdt()).isZero();
        assertThat(totals.paidOutXof()).isZero();
    }

    @Test
    void a_commission_reversal_reduces_the_commission() {
        var totals = KpiLedgerClassifier.aggregate(List.of(
            line(LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, "XOF", "500"),
            line(LedgerEntryType.DEBIT, LedgerAccountCode.COMMISSION_REVENUE, "XOF", "200")));
        assertThat(totals.commissionXof()).isEqualByComparingTo("300");
    }

    @Test
    void daily_series_is_continuous_and_ignores_days_outside_the_period() {
        LocalDate d1 = LocalDate.of(2026, 11, 1);
        var series = KpiLedgerClassifier.dailySeries(d1, d1.plusDays(2), List.of(
            new KpiLedgerClassifier.DailyLine(d1, line(LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, "XOF", "100")),
            new KpiLedgerClassifier.DailyLine(d1.plusDays(2), line(LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, "XOF", "300")),
            new KpiLedgerClassifier.DailyLine(d1.plusDays(9), line(LedgerEntryType.DEBIT, LedgerAccountCode.FCFA_COLLECTION, "XOF", "999"))));

        assertThat(series).hasSize(3);
        assertThat(series.get(d1.plusDays(1)).collectedXof()).isZero();
        assertThat(series.get(d1).collectedXof()).isEqualByComparingTo("100");
        assertThat(series.get(d1.plusDays(2)).collectedXof()).isEqualByComparingTo("300");
    }
}
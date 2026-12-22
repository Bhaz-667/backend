package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
import com.kalos.backend.exception.AdminDashboardException;
import com.kalos.backend.repository.stats.AdminLedgerStatsRepository;
import com.kalos.backend.repository.stats.AdminTransactionStatsRepository;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.admin.gateway.ExchangeRateHealthGateway;
import com.kalos.backend.util.LedgerLineDraft;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminDashboardServiceImplTest {

    @Mock AdminLedgerStatsRepository ledgerStats;
    @Mock AdminTransactionStatsRepository transactionStats;
    @Mock AdminTransactionMapper transactionMapper;
    @Mock AdminProviderMonitoringService monitoring;
    @Mock ExchangeRateHealthGateway rateGateway;
    @Mock SystemConfigService systemConfigService;

    AdminDashboardServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminDashboardServiceImpl(ledgerStats, transactionStats, transactionMapper, monitoring, rateGateway,
                systemConfigService, Clock.fixed(Instant.parse("2026-11-22T12:00:00Z"), ZoneOffset.UTC));
    }

    @Test
    void period_must_be_ordered_and_at_most_90_days() {
        LocalDate d = LocalDate.of(2026, 11, 1);
        assertThatThrownBy(() -> service.volumes(d.plusDays(1), d, "day")).isInstanceOf(AdminDashboardException.class);
        assertThatThrownBy(() -> service.volumes(d, d.plusDays(90), "day")).isInstanceOf(AdminDashboardException.class);   // 91 jours
        assertThatThrownBy(() -> service.volumes(d, d.plusDays(5), "week")).isInstanceOf(AdminDashboardException.class);
    }

    @Test
    void a_90_day_period_is_accepted_and_the_default_is_the_last_30_days() {
        when(ledgerStats.sumCompletedByDay(any(), any())).thenReturn(List.of());
        LocalDate d = LocalDate.of(2026, 8, 1);
        assertThat(service.volumes(d, d.plusDays(89), "day").points()).hasSize(90);

        var defaults = service.volumes(null, null, "day");
        assertThat(defaults.points()).hasSize(30);
        assertThat(defaults.to()).isEqualTo(LocalDate.of(2026, 11, 22));
    }

    @Test
    void volumes_keep_xof_and_usdt_in_separate_columns() {
        when(ledgerStats.sumCompletedByDay(any(), any())).thenReturn(List.of(
                new com.kalos.backend.repository.stats.DailyLedgerRow(2026, 11, 20, LedgerEntryType.DEBIT,
                        LedgerAccountCode.FCFA_COLLECTION, "XOF", new BigDecimal("50000")),
                new com.kalos.backend.repository.stats.DailyLedgerRow(2026, 11, 20, LedgerEntryType.DEBIT,
                        LedgerAccountCode.USDT_HOLDING, "USDT", new BigDecimal("100"))));

        var point = service.volumes(LocalDate.of(2026, 11, 20), LocalDate.of(2026, 11, 20), "day").points().get(0);

        assertThat(point.collectedXof()).isEqualByComparingTo("50000");
        assertThat(point.collectedUsdt()).isEqualByComparingTo("100");
        assertThat(point.paidOutXof()).isZero();
    }

    @Test
    void summary_windows_aggregate_per_currency() {
        when(ledgerStats.sumCompleted(any(), any())).thenReturn(List.of(
                new LedgerLineDraft(LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, "XOF", new BigDecimal("500")),
                new LedgerLineDraft(LedgerEntryType.CREDIT, LedgerAccountCode.COMMISSION_REVENUE, "USDT", new BigDecimal("1.5"))));
        when(transactionStats.countByStatus()).thenReturn(List.of());
        when(transactionStats.findTop500ByStatusIn(any())).thenReturn(List.of());
        when(transactionStats.countByStatusAndRefundExecutedAtIsNull(any())).thenReturn(3L);
        when(monitoring.balances()).thenReturn(mock(ProviderBalancesResponse.class, Answers.RETURNS_DEEP_STUBS));

        var summary = service.summary();

        assertThat(summary.windows()).hasSize(3);
        assertThat(summary.windows()).allSatisfy(w -> {
            assertThat(w.commissionXof()).isEqualByComparingTo("500");
            assertThat(w.commissionUsdt()).isEqualByComparingTo("1.5");
        });
    }
}
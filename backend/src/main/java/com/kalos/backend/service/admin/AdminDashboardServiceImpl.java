package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.DailyPointResponse;
import com.kalos.backend.dto.admin.DashboardSummaryResponse;
import com.kalos.backend.dto.admin.HealthView;
import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.dto.admin.ProviderState;
import com.kalos.backend.dto.admin.RateFreshness;
import com.kalos.backend.dto.admin.RateHealthView;
import com.kalos.backend.dto.admin.VolumeSeriesResponse;
import com.kalos.backend.dto.admin.WindowTotalsResponse;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.AdminDashboardException;
import com.kalos.backend.repository.stats.AdminLedgerStatsRepository;
import com.kalos.backend.repository.stats.AdminTransactionStatsRepository;
import com.kalos.backend.repository.stats.StatusCountRow;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.admin.gateway.ExchangeRateHealthGateway;
import com.kalos.backend.util.ConfigRules;
import com.kalos.backend.util.KpiLedgerClassifier;
import com.kalos.backend.util.KpiLedgerClassifier.Totals;
import com.kalos.backend.util.LedgerLineDraft;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdminDashboardServiceImpl implements AdminDashboardService {

    static final int MAX_WINDOW_DAYS = 90;
    static final int DEFAULT_WINDOW_DAYS = 30;
    private static final int DEFAULT_RATE_MAX_AGE_DAYS = 5;

    private final AdminLedgerStatsRepository ledgerStats;
    private final AdminTransactionStatsRepository transactionStats;
    private final AdminTransactionMapper transactionMapper;
    private final AdminProviderMonitoringService monitoring;
    private final ExchangeRateHealthGateway rateGateway;
    private final SystemConfigService systemConfigService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public DashboardSummaryResponse summary() {
        Instant now = Instant.now(clock);
        List<WindowTotalsResponse> windows = new ArrayList<>();
        windows.add(window("24h", Duration.ofHours(24), now));
        windows.add(window("7d", Duration.ofDays(7), now));
        windows.add(window("30d", Duration.ofDays(30), now));

        Map<TransactionStatus, Long> counts = new EnumMap<>(TransactionStatus.class);
        for (TransactionStatus s : TransactionStatus.values()) {
            counts.put(s, 0L);
        }
        for (StatusCountRow row : transactionStats.countByStatus()) {
            counts.put(row.status(), row.count());
        }

        long manualReview = transactionStats.findTop500ByStatusIn(
                EnumSet.of(TransactionStatus.PAYMENT_PROCESSING, TransactionStatus.CRYPTO_PAYOUT_PROCESSING)).stream()
            .filter(transactionMapper::manualReview).count();
        long pendingRefunds = transactionStats.countByStatusAndRefundExecutedAtIsNull(TransactionStatus.REFUNDED);

        return new DashboardSummaryResponse(now, windows, counts, manualReview, pendingRefunds, health(now));
    }

    @Override
    @Transactional(readOnly = true)
    public VolumeSeriesResponse volumes(LocalDate from, LocalDate to, String groupBy) {
        if (groupBy != null && !"day".equals(groupBy)) {
            throw AdminDashboardException.invalidPeriod("Seul groupBy=day est supporté.");
        }
        LocalDate today = LocalDate.now(clock.withZone(ZoneOffset.UTC));
        LocalDate end = to != null ? to : today;
        LocalDate start = from != null ? from : end.minusDays(DEFAULT_WINDOW_DAYS - 1L);
        if (start.isAfter(end)) {
            throw AdminDashboardException.invalidPeriod("La date de début doit précéder ou égaler la date de fin.");
        }
        if (java.time.temporal.ChronoUnit.DAYS.between(start, end) + 1 > MAX_WINDOW_DAYS) {
            throw AdminDashboardException.invalidPeriod("La période ne peut pas dépasser " + MAX_WINDOW_DAYS + " jours.");
        }

        Instant fromInstant = start.atStartOfDay().toInstant(ZoneOffset.UTC);
        Instant toInstant = end.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        List<KpiLedgerClassifier.DailyLine> lines = ledgerStats.sumCompletedByDay(fromInstant, toInstant).stream()
            .map(r -> new KpiLedgerClassifier.DailyLine(LocalDate.of(r.year(), r.month(), r.day()),
                new LedgerLineDraft(r.type(), r.account(), r.currency(), r.amount())))
            .toList();

        List<DailyPointResponse> points = KpiLedgerClassifier.dailySeries(start, end, lines).entrySet().stream()
            .map(e -> new DailyPointResponse(e.getKey(), e.getValue().collectedXof(), e.getValue().paidOutXof(),
                e.getValue().collectedUsdt(), e.getValue().paidOutUsdt(),
                e.getValue().commissionXof(), e.getValue().commissionUsdt()))
            .toList();
        return new VolumeSeriesResponse(start, end, "day", points);
    }

    @Override
    public ProviderBalancesResponse balances() {
        return monitoring.balances();
    }

    // ---------------------------------------------------------------------

    private WindowTotalsResponse window(String label, Duration length, Instant now) {
        Totals t = KpiLedgerClassifier.aggregate(ledgerStats.sumCompleted(now.minus(length), now));
        return new WindowTotalsResponse(label, t.collectedXof(), t.paidOutXof(), t.collectedUsdt(), t.paidOutUsdt(),
            t.commissionXof(), t.commissionUsdt());
    }

    private HealthView health(Instant now) {
        ProviderBalancesResponse balances = monitoring.balances();
        return new HealthView(balances.coinPayments().state(), balances.payDunya().state(), rateHealth(now),
            balances.criticalAlert());
    }

    /** Observe la fraîcheur du taux USD/XOF ; ne la fait pas respecter (le 503 reste dans le service de taux). */
    RateHealthView rateHealth(Instant now) {
        int maxAge = systemConfigService.getInt(ConfigRules.RATE_MAX_AGE, DEFAULT_RATE_MAX_AGE_DAYS);
        Optional<Instant> fetchedAt;
        try {
            fetchedAt = rateGateway.activeRateFetchedAt();
        } catch (RuntimeException e) {
            return new RateHealthView(RateFreshness.UNAVAILABLE, null, null, maxAge);
        }
        if (fetchedAt.isEmpty()) {
            return new RateHealthView(RateFreshness.UNAVAILABLE, null, null, maxAge);
        }
        long ageDays = Duration.between(fetchedAt.get(), now).toDays();
        boolean stale = Duration.between(fetchedAt.get(), now).compareTo(Duration.ofDays(maxAge)) > 0;
        return new RateHealthView(stale ? RateFreshness.STALE : RateFreshness.FRESH, fetchedAt.get(), ageDays, maxAge);
    }
}
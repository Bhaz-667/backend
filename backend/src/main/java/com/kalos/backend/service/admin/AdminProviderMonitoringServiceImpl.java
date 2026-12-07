package com.kalos.backend.service.admin;

import com.kalos.backend.config.AdminMonitoringProperties;
import com.kalos.backend.dto.admin.LiquidityView;
import com.kalos.backend.dto.admin.NetworkLiquidityView;
import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.dto.admin.ProviderState;
import com.kalos.backend.dto.admin.ProviderStateView;
import com.kalos.backend.repository.stats.AdminLedgerStatsRepository;
import com.kalos.backend.repository.stats.AdminTransactionStatsRepository;
import com.kalos.backend.repository.stats.CommitmentRow;
import com.kalos.backend.repository.stats.RefundPayableRow;
import com.kalos.backend.service.admin.gateway.CryptoBalanceGateway;
import com.kalos.backend.service.admin.gateway.MobileMoneyBalanceGateway;
import com.kalos.backend.util.LiquidityCalculator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Pas de @Transactional : l'appel aux fournisseurs est du HTTP, et aucune connexion de base ne doit rester
 * ouverte pendant ce temps. Chaque lecture de dépôt a sa propre transaction courte.
 * Les engagements ne mélangent jamais les devises : USDT par réseau d'un côté, XOF de l'autre.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminProviderMonitoringServiceImpl implements AdminProviderMonitoringService {

    private final CryptoBalanceGateway cryptoGateway;
    private final MobileMoneyBalanceGateway mobileMoneyGateway;
    private final AdminTransactionStatsRepository transactionStats;
    private final AdminLedgerStatsRepository ledgerStats;
    private final AdminMonitoringProperties properties;
    private final Clock clock;

    private ProviderBalancesResponse cached;
    private Instant cachedAt;

    @Override
    public synchronized ProviderBalancesResponse balances() {
        Instant now = Instant.now(clock);
        if (cached != null && cachedAt.plus(properties.getBalanceCacheTtl()).isAfter(now)) {
            return cached;
        }
        cached = compute(now);
        cachedAt = now;
        return cached;
    }

    private ProviderBalancesResponse compute(Instant now) {
        // --- CoinPayments : isolé, jamais d'exception vers le dashboard
        Map<String, BigDecimal> usdtBalances = new HashMap<>();
        properties.getCoinCodes().keySet().forEach(n -> usdtBalances.put(n, null));
        ProviderStateView coinState;
        try {
            usdtBalances.putAll(cryptoGateway.availableBalances());
            coinState = new ProviderStateView("COINPAYMENTS", ProviderState.AVAILABLE, null);
        } catch (RuntimeException e) {
            log.warn("Solde CoinPayments indisponible : {}", e.getClass().getSimpleName());
            coinState = new ProviderStateView("COINPAYMENTS", ProviderState.UNAVAILABLE, "CoinPayments est indisponible ou a répondu en erreur.");
        }

        // --- PayDunya : même isolation
        BigDecimal xofBalance = null;
        ProviderStateView payDunyaState;
        try {
            xofBalance = mobileMoneyGateway.availableBalanceXof();
            payDunyaState = new ProviderStateView("PAYDUNYA", ProviderState.AVAILABLE, null);
        } catch (RuntimeException e) {
            log.warn("Solde PayDunya indisponible : {}", e.getClass().getSimpleName());
            payDunyaState = new ProviderStateView("PAYDUNYA", ProviderState.UNAVAILABLE, "PayDunya est indisponible ou a répondu en erreur.");
        }

        // --- Engagements ouverts, une devise à la fois
        List<RefundPayableRow> refunds = ledgerStats.openRefundPayable().stream()
            .filter(r -> r.net() != null && r.net().signum() > 0).toList();

        Map<String, BigDecimal> usdtByNetwork = new HashMap<>();
        BigDecimal usdtTotal = BigDecimal.ZERO;
        for (CommitmentRow row : transactionStats.usdtPayoutsInProgress()) {
            BigDecimal amount = nz(row.amount());
            usdtTotal = usdtTotal.add(amount);
            if (row.network() != null) {
                usdtByNetwork.merge(row.network().name(), amount, BigDecimal::add);
            }
        }
        BigDecimal xofCommitments = nz(transactionStats.sumFcfaPaymentProcessing());
        for (RefundPayableRow r : refunds) {
            if ("USDT".equals(r.currency())) {
                usdtTotal = usdtTotal.add(r.net());
                if (r.network() != null) {
                    usdtByNetwork.merge(r.network().name(), r.net(), BigDecimal::add);
                }
            } else if ("XOF".equals(r.currency())) {
                xofCommitments = xofCommitments.add(r.net());
            }
        }

        LiquidityCalculator.UsdtReport usdt = LiquidityCalculator.assessUsdt(usdtBalances, usdtByNetwork, usdtTotal,
            properties.getUsdtSafetyThreshold());
        LiquidityCalculator.Assessment xof = LiquidityCalculator.assess(xofBalance, xofCommitments, properties.getXofSafetyThreshold());

        List<NetworkLiquidityView> networks = usdt.perNetwork().entrySet().stream()
            .map(e -> new NetworkLiquidityView(e.getKey(), view("USDT", e.getValue()))).toList();
        LiquidityView usdtGlobal = view("USDT", usdt.global());
        LiquidityView xofView = view("XOF", xof);

        return new ProviderBalancesResponse(now, coinState, payDunyaState, networks, usdtGlobal, xofView,
            usdt.criticalAlert() || xof.criticalAlert());
    }

    private static LiquidityView view(String currency, LiquidityCalculator.Assessment a) {
        return new LiquidityView(currency, a.status(), a.criticalAlert(), a.balance(), a.commitments(),
            a.safetyThreshold(), a.shortfall(), a.headroom());
    }

    private static BigDecimal nz(BigDecimal v) {
        return v == null ? BigDecimal.ZERO : v;
    }
}
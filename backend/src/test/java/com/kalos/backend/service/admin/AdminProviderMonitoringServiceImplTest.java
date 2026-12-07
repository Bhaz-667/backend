package com.kalos.backend.service.admin;

import com.kalos.backend.config.AdminMonitoringProperties;
import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.dto.admin.ProviderState;
import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.LiquidityStatus;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.repository.stats.AdminLedgerStatsRepository;
import com.kalos.backend.repository.stats.AdminTransactionStatsRepository;
import com.kalos.backend.repository.stats.CommitmentRow;
import com.kalos.backend.repository.stats.RefundPayableRow;
import com.kalos.backend.service.admin.gateway.CryptoBalanceGateway;
import com.kalos.backend.service.admin.gateway.MobileMoneyBalanceGateway;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminProviderMonitoringServiceImplTest {

    @Mock CryptoBalanceGateway crypto;
    @Mock MobileMoneyBalanceGateway mobileMoney;
    @Mock AdminTransactionStatsRepository transactionStats;
    @Mock AdminLedgerStatsRepository ledgerStats;

    AdminProviderMonitoringServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AdminProviderMonitoringServiceImpl(crypto, mobileMoney, transactionStats, ledgerStats,
            new AdminMonitoringProperties(), Clock.fixed(Instant.parse("2026-11-22T12:00:00Z"), ZoneOffset.UTC));
    }

    private static BigDecimal d(String s) { return new BigDecimal(s); }

    @Test
    void normal_case_has_no_alert_and_keeps_currencies_apart() {
        when(crypto.availableBalances()).thenReturn(Map.of("USDT_TRC20", d("1000"), "USDT_BEP20", d("500")));
        when(mobileMoney.availableBalanceXof()).thenReturn(d("2000000"));
        when(transactionStats.usdtPayoutsInProgress()).thenReturn(List.of(new CommitmentRow(CryptoNetworkCode.USDT_TRC20, d("100"))));
        when(transactionStats.sumFcfaPaymentProcessing()).thenReturn(d("300000"));
        when(ledgerStats.openRefundPayable()).thenReturn(List.of());

        ProviderBalancesResponse r = service.balances();

        assertThat(r.criticalAlert()).isFalse();
        assertThat(r.usdtGlobal().commitments()).isEqualByComparingTo("100");
        assertThat(r.xof().commitments()).isEqualByComparingTo("300000");
        assertThat(r.usdtGlobal().currency()).isEqualTo("USDT");
        assertThat(r.xof().currency()).isEqualTo("XOF");
    }

    @Test
    void open_refund_debts_are_added_to_the_commitments_of_their_own_currency_only() {
        when(crypto.availableBalances()).thenReturn(Map.of("USDT_TRC20", d("150"), "USDT_BEP20", d("500")));
        when(mobileMoney.availableBalanceXof()).thenReturn(d("100000"));
        when(transactionStats.usdtPayoutsInProgress()).thenReturn(List.of(new CommitmentRow(CryptoNetworkCode.USDT_TRC20, d("100"))));
        when(transactionStats.sumFcfaPaymentProcessing()).thenReturn(d("40000"));
        when(ledgerStats.openRefundPayable()).thenReturn(List.of(
            new RefundPayableRow(CryptoNetworkCode.USDT_TRC20, "USDT", d("80")),    // dette USDT Flux 1
            new RefundPayableRow(CryptoNetworkCode.USDT_BEP20, "XOF", d("70000")), // dette XOF Flux 2
            new RefundPayableRow(CryptoNetworkCode.USDT_TRC20, "USDT", d("0"))));   // soldée : ignorée

        ProviderBalancesResponse r = service.balances();

        assertThat(r.usdtGlobal().commitments()).isEqualByComparingTo("180");        // 100 + 80, jamais + 70000
        assertThat(r.xof().commitments()).isEqualByComparingTo("110000");            // 40000 + 70000
        assertThat(r.xof().status()).isEqualTo(LiquidityStatus.INSUFFICIENT);        // 100000 < 110000
        assertThat(r.usdtNetworks().stream().filter(n -> n.network().equals("USDT_TRC20")).findFirst().orElseThrow()
            .liquidity().status()).isEqualTo(LiquidityStatus.INSUFFICIENT);          // 150 < 180
        assertThat(r.criticalAlert()).isTrue();
    }

    @Test
    void coinpayments_down_gives_unavailable_and_unknown_without_any_exception() {
        when(crypto.availableBalances()).thenThrow(new ExternalProviderException("CoinPayments", "timeout secret-detail"));
        when(mobileMoney.availableBalanceXof()).thenReturn(d("2000000"));
        when(transactionStats.usdtPayoutsInProgress()).thenReturn(List.of());
        when(transactionStats.sumFcfaPaymentProcessing()).thenReturn(null);
        when(ledgerStats.openRefundPayable()).thenReturn(List.of());

        ProviderBalancesResponse r = service.balances();

        assertThat(r.coinPayments().state()).isEqualTo(ProviderState.UNAVAILABLE);
        assertThat(r.coinPayments().message()).doesNotContain("secret-detail");
        assertThat(r.payDunya().state()).isEqualTo(ProviderState.AVAILABLE);
        assertThat(r.usdtGlobal().status()).isEqualTo(LiquidityStatus.UNKNOWN);
        assertThat(r.usdtGlobal().balance()).isNull();
    }

    @Test
    void paydunya_down_gives_unknown_xof_and_the_usdt_side_is_still_evaluated() {
        when(crypto.availableBalances()).thenReturn(Map.of("USDT_TRC20", d("1000"), "USDT_BEP20", d("1000")));
        when(mobileMoney.availableBalanceXof()).thenThrow(new IllegalStateException("boom"));
        when(transactionStats.usdtPayoutsInProgress()).thenReturn(List.of());
        when(transactionStats.sumFcfaPaymentProcessing()).thenReturn(d("1000"));
        when(ledgerStats.openRefundPayable()).thenReturn(List.of());

        ProviderBalancesResponse r = service.balances();

        assertThat(r.payDunya().state()).isEqualTo(ProviderState.UNAVAILABLE);
        assertThat(r.xof().status()).isEqualTo(LiquidityStatus.UNKNOWN);
        assertThat(r.usdtGlobal().status()).isEqualTo(LiquidityStatus.OK);
    }

    @Test
    void a_second_call_within_the_ttl_is_served_from_the_cache() {
        when(crypto.availableBalances()).thenReturn(Map.of("USDT_TRC20", d("1000"), "USDT_BEP20", d("1000")));
        when(mobileMoney.availableBalanceXof()).thenReturn(d("2000000"));
        when(transactionStats.usdtPayoutsInProgress()).thenReturn(List.of());
        when(transactionStats.sumFcfaPaymentProcessing()).thenReturn(null);
        when(ledgerStats.openRefundPayable()).thenReturn(List.of());

        service.balances();
        service.balances();

        verify(crypto, times(1)).availableBalances();
    }
}
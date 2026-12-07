package com.kalos.backend.client.coinpayments;

import com.kalos.backend.enums.CryptoNetworkCode;

/**
 * Traduit nos codes réseau internes vers les codes de devise attendus par l'API CoinPayments.
 */
public final class CoinPaymentsCurrencyCodeMapper {

    private CoinPaymentsCurrencyCodeMapper() {
    }

    public static String toCoinPaymentsCode(CryptoNetworkCode networkCode) {
        return switch (networkCode) {
            case USDT_TRC20 -> "USDT.TRC20";
            case USDT_BEP20 -> "USDT.BEP20";
        };
    }
}
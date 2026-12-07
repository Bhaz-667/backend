package com.kalos.backend.util;

import com.kalos.backend.exception.TransactionAmountTooLowException;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Calcul financier du Flux 2 (Mobile Money -> Crypto), pur et sans dépendance Spring.
 *
 * Règles :
 *  - grossUsdt      = amountFcfa / rate                           (6 décimales, HALF_UP)
 *  - commissionUsdt = grossUsdt x taux% / 100                     (6 décimales, HALF_UP)
 *  - commissionFcfa = amountFcfa x taux% / 100                    (ENTIER, HALF_UP — information d'affichage)
 *  - netUsdt        = grossUsdt - commissionUsdt - networkFeeUsdt (par soustraction : aucun écart d'arrondi)
 * Invariant garanti : grossUsdt = netUsdt + commissionUsdt + networkFeeUsdt.
 */
public final class Flow2QuoteCalculator {

    private static final int USDT_SCALE = 6;
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private Flow2QuoteCalculator() {
    }

    public record Flow2Quote(
            BigDecimal amountFcfa,
            BigDecimal exchangeRate,
            BigDecimal grossUsdt,
            BigDecimal commissionUsdt,
            BigDecimal commissionFcfa,
            BigDecimal networkFeeUsdt,
            BigDecimal netUsdt
    ) {
    }

    /**
     * @param networkFeeUsdt frais réseau estimés ; prélevés sur le net de l'utilisateur seulement si deductNetworkFee.
     * @throws TransactionAmountTooLowException si le net n'est pas strictement positif.
     */
    public static Flow2Quote compute(
            BigDecimal amountFcfa,
            BigDecimal exchangeRate,
            BigDecimal commissionRatePercent,
            BigDecimal networkFeeUsdt,
            boolean deductNetworkFee
    ) {
        BigDecimal grossUsdt = amountFcfa.divide(exchangeRate, USDT_SCALE, RoundingMode.HALF_UP);
        BigDecimal commissionUsdt = grossUsdt.multiply(commissionRatePercent)
                .divide(HUNDRED, USDT_SCALE, RoundingMode.HALF_UP);
        BigDecimal commissionFcfa = amountFcfa.multiply(commissionRatePercent)
                .divide(HUNDRED, 0, RoundingMode.HALF_UP);
        BigDecimal fee = deductNetworkFee ? networkFeeUsdt.setScale(USDT_SCALE, RoundingMode.HALF_UP)
                : BigDecimal.ZERO.setScale(USDT_SCALE);

        BigDecimal netUsdt = grossUsdt.subtract(commissionUsdt).subtract(fee);
        if (netUsdt.signum() <= 0) {
            throw new TransactionAmountTooLowException(amountFcfa, fee);
        }
        return new Flow2Quote(amountFcfa, exchangeRate, grossUsdt, commissionUsdt, commissionFcfa, fee, netUsdt);
    }
}
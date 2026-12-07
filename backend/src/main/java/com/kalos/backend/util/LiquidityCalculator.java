package com.kalos.backend.util;

import com.kalos.backend.enums.LiquidityStatus;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

/**
 * Alertes de liquidité. Pur, BigDecimal uniquement. Une évaluation ne porte jamais que sur UNE devise :
 * l'appelant fournit des montants XOF ou des montants USDT, jamais un mélange.
 */
public final class LiquidityCalculator {

    public record Assessment(LiquidityStatus status, boolean criticalAlert, BigDecimal balance, BigDecimal commitments,
                             BigDecimal safetyThreshold, BigDecimal shortfall, BigDecimal headroom) {
    }

    public record UsdtReport(Map<String, Assessment> perNetwork, Assessment global, boolean criticalAlert) {
    }

    private LiquidityCalculator() {
    }

    /**
     * @param balance solde disponible, ou null si le fournisseur est indisponible
     * @param commitments engagements ouverts (jamais null)
     * @param safetyThreshold solde minimal souhaité (jamais null)
     */
    public static Assessment assess(BigDecimal balance, BigDecimal commitments, BigDecimal safetyThreshold) {
        if (commitments == null || safetyThreshold == null || commitments.signum() < 0 || safetyThreshold.signum() < 0) {
            throw new IllegalArgumentException("Engagements et seuil doivent être renseignés et positifs ou nuls");
        }
        if (balance == null) {
            return new Assessment(LiquidityStatus.UNKNOWN, false, null, commitments, safetyThreshold, null, null);
        }
        BigDecimal headroom = balance.subtract(commitments);
        BigDecimal shortfall = headroom.signum() < 0 ? headroom.negate() : BigDecimal.ZERO;
        LiquidityStatus status;
        if (balance.compareTo(commitments) < 0) {
            status = LiquidityStatus.INSUFFICIENT;
        } else if (balance.compareTo(safetyThreshold) < 0) {
            status = LiquidityStatus.BELOW_SAFETY_THRESHOLD;
        } else {
            status = LiquidityStatus.OK;
        }
        boolean critical = status == LiquidityStatus.INSUFFICIENT || status == LiquidityStatus.BELOW_SAFETY_THRESHOLD;
        return new Assessment(status, critical, balance, commitments, safetyThreshold, shortfall, headroom);
    }

    /**
     * USDT par réseau (un solde TRC20 ne peut pas payer un retrait BEP20) puis global.
     *
     * @param balancesByNetwork réseau -> solde ; valeur null = indisponible
     * @param commitmentsByNetwork réseau -> engagements
     * @param totalCommitments engagements totaux (inclut d'éventuels engagements sans réseau)
     */
    public static UsdtReport assessUsdt(Map<String, BigDecimal> balancesByNetwork,
                                        Map<String, BigDecimal> commitmentsByNetwork,
                                        BigDecimal totalCommitments, BigDecimal safetyThreshold) {
        Map<String, Assessment> perNetwork = new LinkedHashMap<>();
        TreeMap<String, Boolean> networks = new TreeMap<>();
        balancesByNetwork.keySet().forEach(n -> networks.put(n, true));
        commitmentsByNetwork.keySet().forEach(n -> networks.put(n, true));

        BigDecimal globalBalance = BigDecimal.ZERO;
        boolean allKnown = !networks.isEmpty();
        for (String network : networks.keySet()) {
            BigDecimal balance = balancesByNetwork.get(network);
            BigDecimal commitments = commitmentsByNetwork.getOrDefault(network, BigDecimal.ZERO);
            perNetwork.put(network, assess(balance, commitments, safetyThreshold));
            if (balance == null) {
                allKnown = false;
            } else {
                globalBalance = globalBalance.add(balance);
            }
        }
        Assessment global = assess(allKnown ? globalBalance : null, totalCommitments, safetyThreshold);
        boolean critical = global.criticalAlert() || perNetwork.values().stream().anyMatch(Assessment::criticalAlert);
        return new UsdtReport(perNetwork, global, critical);
    }
}
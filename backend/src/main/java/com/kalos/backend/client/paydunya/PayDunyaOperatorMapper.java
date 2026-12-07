package com.kalos.backend.client.paydunya;

import com.kalos.backend.enums.MobileMoneyOperator;

/** Codes withdraw_mode de la doc PayDunya v2 pour le Togo. Les autres opérateurs ne sont pas ouverts (Phase E+). */
public final class PayDunyaOperatorMapper {

    private PayDunyaOperatorMapper() {
    }

    public static String toWithdrawMode(MobileMoneyOperator operator) {
        return switch (operator) {
            case MIXX_BY_YAS -> "t-money-togo";
            case MOOV_AFRICA -> "moov-togo";
            default -> throw new IllegalArgumentException("Opérateur non supporté pour le versement : " + operator);
        };
    }
}
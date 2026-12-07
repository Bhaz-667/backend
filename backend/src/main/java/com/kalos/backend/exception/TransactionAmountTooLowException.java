package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

/** Montant trop faible : après commission (et frais réseau éventuels), il ne reste rien à envoyer. */
public class TransactionAmountTooLowException extends KalosBusinessException {

    public TransactionAmountTooLowException(BigDecimal amountFcfa, BigDecimal feeUsdt) {
        super("AMOUNT_TOO_LOW_FOR_NETWORK_FEE",
                "Le montant de " + amountFcfa.toPlainString() + " FCFA est trop faible pour couvrir la commission et les frais réseau ("
                        + feeUsdt.toPlainString() + " USDT). Augmentez le montant.",
                HttpStatus.UNPROCESSABLE_ENTITY);
    }
}
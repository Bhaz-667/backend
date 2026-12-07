package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

public class TransactionAmountOutOfRangeException extends KalosBusinessException {

    public TransactionAmountOutOfRangeException(BigDecimal amount, BigDecimal min, BigDecimal max) {
        super("TRANSACTION_AMOUNT_OUT_OF_RANGE",
                String.format("Le montant envoyé (%s FCFA) est hors des bornes autorisées [%s ; %s]", amount, min, max),
                HttpStatus.BAD_REQUEST);
    }
}
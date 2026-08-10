package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

import java.math.BigDecimal;

public class TransactionAmountOutOfRangeException extends KalosBusinessException {

    public TransactionAmountOutOfRangeException(BigDecimal amount, BigDecimal min, BigDecimal max) {
        super(String.format("Le montant %s FCFA est hors des bornes autorisées [%s ; %s]", amount, min, max),
                HttpStatus.BAD_REQUEST);
    }
}
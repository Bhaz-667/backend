package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Racine commune de toutes les exceptions métier KALOS. Porte à la fois le statut HTTP cible
 * et un code d'erreur technique stable (errorCode), pour que GlobalExceptionHandler (Étape 9)
 * n'ait jamais besoin de connaître le type concret de chaque sous-classe.
 */
public abstract class KalosBusinessException extends RuntimeException {

    private final HttpStatus httpStatus;
    private final String errorCode;

    protected KalosBusinessException(String errorCode, String message, HttpStatus httpStatus) {
        super(message);
        this.errorCode = errorCode;
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class ExternalProviderException extends KalosBusinessException {

    public ExternalProviderException(String provider, String message) {
        super("EXTERNAL_PROVIDER_ERROR", "[" + provider + "] " + message, HttpStatus.SERVICE_UNAVAILABLE);
    }

    public ExternalProviderException(String provider, String message, Throwable cause) {
        super("EXTERNAL_PROVIDER_ERROR", "[" + provider + "] " + message, HttpStatus.SERVICE_UNAVAILABLE);
        initCause(cause);
    }
}
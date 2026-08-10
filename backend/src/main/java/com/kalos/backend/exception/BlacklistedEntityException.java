package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class BlacklistedEntityException extends KalosBusinessException {

    public BlacklistedEntityException(String message) {
        super(message, HttpStatus.FORBIDDEN);
    }
}
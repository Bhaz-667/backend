package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class UnsupportedPhoneNumberException extends KalosBusinessException {

    public UnsupportedPhoneNumberException(String message) {
        super("UNSUPPORTED_PHONE_NUMBER", message, HttpStatus.BAD_REQUEST);
    }
}
package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class AdminDashboardException extends KalosBusinessException {

    private AdminDashboardException(String code, String message) {
        super(code, message, HttpStatus.BAD_REQUEST);
    }

    public static AdminDashboardException invalidPeriod(String message) {
        return new AdminDashboardException("INVALID_PERIOD", message);
    }
}
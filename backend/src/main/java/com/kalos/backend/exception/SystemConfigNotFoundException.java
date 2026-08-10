package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class SystemConfigNotFoundException extends KalosBusinessException {

    public SystemConfigNotFoundException(String key) {
        super("Paramètre système obligatoire introuvable en base : " + key, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
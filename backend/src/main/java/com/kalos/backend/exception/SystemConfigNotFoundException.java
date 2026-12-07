package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class SystemConfigNotFoundException extends KalosBusinessException {

    public SystemConfigNotFoundException(String key) {
        super("SYSTEM_CONFIG_NOT_FOUND",
                "Paramètre système obligatoire introuvable en base : " + key,
                HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
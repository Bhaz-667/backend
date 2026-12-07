package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class AdminConfigException extends KalosBusinessException {

    private AdminConfigException(String code, String message, HttpStatus status) {
        super(code, message, status);
    }

    public static AdminConfigException keyNotAllowed() {
        return new AdminConfigException("CONFIG_KEY_NOT_ALLOWED", "Ce paramètre n'est pas administrable.", HttpStatus.FORBIDDEN);
    }

    /** Valeur invalide, hors bornes ou incohérente avec une autre clé : le code vient de ConfigRules. */
    public static AdminConfigException rejected(String code, String message) {
        return new AdminConfigException(code, message, HttpStatus.BAD_REQUEST);
    }

    public static AdminConfigException notConfigured(String key) {
        return new AdminConfigException("CONFIG_NOT_INITIALIZED", "Le paramètre " + key + " n'existe pas en base.", HttpStatus.CONFLICT);
    }
}
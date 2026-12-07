package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class AdminAccountException extends KalosBusinessException {

    private AdminAccountException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status);
    }

    public static AdminAccountException notFound() {
        return new AdminAccountException("ADMIN_NOT_FOUND", "Administrateur introuvable.", HttpStatus.NOT_FOUND);
    }

    public static AdminAccountException emailAlreadyUsed() {
        return new AdminAccountException("ADMIN_EMAIL_ALREADY_USED",
            "Un administrateur utilise déjà cette adresse e-mail.", HttpStatus.CONFLICT);
    }

    public static AdminAccountException lastSuperAdmin() {
        return new AdminAccountException("LAST_ACTIVE_SUPER_ADMIN",
            "Opération refusée : elle supprimerait le dernier SUPER_ADMIN actif.", HttpStatus.CONFLICT);
    }

    public static AdminAccountException alreadySuspended() {
        return new AdminAccountException("ADMIN_ALREADY_SUSPENDED",
            "Ce compte est déjà suspendu.", HttpStatus.CONFLICT);
    }
}
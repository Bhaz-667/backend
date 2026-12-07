package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

/** Erreurs d'authentification du back-office. Les messages sont volontairement génériques (pas d'énumération de comptes). */
public class AdminSecurityException extends KalosBusinessException {

    private AdminSecurityException(String errorCode, String message, HttpStatus status) {
        super(errorCode, message, status);
    }

    public static AdminSecurityException invalidCredentials() {
        return new AdminSecurityException("INVALID_CREDENTIALS",
                "Identifiants ou code de vérification invalides.", HttpStatus.UNAUTHORIZED);
    }

    public static AdminSecurityException invalidRefreshToken() {
        return new AdminSecurityException("INVALID_REFRESH_TOKEN",
                "Session expirée ou invalide. Veuillez vous reconnecter.", HttpStatus.UNAUTHORIZED);
    }

    public static AdminSecurityException totpAlreadyEnrolled() {
        return new AdminSecurityException("TOTP_ALREADY_ENROLLED",
                "L'authentification à deux facteurs est déjà configurée.", HttpStatus.CONFLICT);
    }

    public static AdminSecurityException totpEnrollmentNotStarted() {
        return new AdminSecurityException("TOTP_ENROLLMENT_NOT_STARTED",
                "L'enrôlement TOTP n'a pas été démarré.", HttpStatus.CONFLICT);
    }

    public static AdminSecurityException weakPassword(String reason) {
        return new AdminSecurityException("WEAK_PASSWORD", reason, HttpStatus.BAD_REQUEST);
    }
}
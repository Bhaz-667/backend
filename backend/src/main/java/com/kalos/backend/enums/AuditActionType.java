package com.kalos.backend.enums;

public enum AuditActionType {
    // --- Authentification et comptes ---
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOGOUT,
    TOKEN_REUSE_DETECTED,
    TOTP_ENROLLED,
    TOTP_RESET,
    PASSWORD_CHANGED,
    ADMIN_PASSWORD_RESET,
    ADMIN_CREATED,
    ADMIN_ROLES_CHANGED,
    ADMIN_SUSPENDED,
    ADMIN_REACTIVATED,
    ACCESS_DENIED,

    // --- Transactions ---
    RESOLVE_MANUAL_REVIEW,
    REFUND_MARK_PAID,
    RETRY_RECONCILIATION,
    TRANSACTION_NOTE,

    // --- Configuration et conformité ---
    UPDATE_CONFIG,
    BLACKLIST_ADD,
    BLACKLIST_REMOVE,
    VIEW_SENSITIVE_DATA
}
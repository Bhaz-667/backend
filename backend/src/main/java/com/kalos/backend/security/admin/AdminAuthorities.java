package com.kalos.backend.security.admin;

/** Expressions SpEL prêtes pour @PreAuthorize (constantes : exigé par les annotations). Pas de hiérarchie de rôles. */
public final class AdminAuthorities {

    /** Autorité portée uniquement par un jeton d'enrôlement TOTP. */
    public static final String TOTP_ENROLLMENT = "TOTP_ENROLLMENT";

    public static final String ONLY_SUPER_ADMIN = "hasRole('SUPER_ADMIN')";
    public static final String FINANCE = "hasAnyRole('SUPER_ADMIN','FINANCE_OPERATOR')";
    public static final String COMPLIANCE = "hasAnyRole('SUPER_ADMIN','COMPLIANCE_OFFICER')";
    public static final String NOTE_WRITERS = "hasAnyRole('SUPER_ADMIN','FINANCE_OPERATOR','COMPLIANCE_OFFICER')";
    public static final String ANY_ADMIN =
            "hasAnyRole('SUPER_ADMIN','FINANCE_OPERATOR','COMPLIANCE_OFFICER','SUPPORT_READ_ONLY')";
    public static final String ENROLLMENT = "hasAuthority('TOTP_ENROLLMENT')";

    private AdminAuthorities() {
    }
}
package com.kalos.backend.enums;

/** Rôles du back-office. Stockés sans le préfixe "ROLE_" ; Spring Security l'ajoute pour hasRole(...). */
public enum AdminRole {
    /** Accès total : gestion des comptes admin, clés système critiques. */
    SUPER_ADMIN,
    /** Résolution des transactions ambiguës, remboursements, solvabilité. */
    FINANCE_OPERATOR,
    /** Consultation de l'audit, gestion de la liste noire. */
    COMPLIANCE_OFFICER,
    /** Lecture seule : transactions et journaux de webhooks. */
    SUPPORT_READ_ONLY
}
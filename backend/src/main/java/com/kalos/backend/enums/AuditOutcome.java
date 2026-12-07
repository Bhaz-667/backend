package com.kalos.backend.enums;

public enum AuditOutcome {
    SUCCESS,
    /** Action refusée (droits insuffisants, état incompatible) : tracée, sans effet. */
    DENIED,
    /** Action tentée mais en échec technique. */
    FAILURE
}
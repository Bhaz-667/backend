package com.kalos.backend.enums;

/**
 * Type de la valeur stockée dans SystemConfig, pour un parsing sûr côté application.
 */
public enum ConfigValueType {
    STRING,
    INTEGER,
    DECIMAL,
    BOOLEAN,
    JSON
}
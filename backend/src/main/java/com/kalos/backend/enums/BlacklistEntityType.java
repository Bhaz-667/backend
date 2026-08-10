package com.kalos.backend.enums;

/**
 * Type d'entité bloquée par le module anti-fraude.
 */
public enum BlacklistEntityType {
    WALLET_ADDRESS,
    PHONE_NUMBER,
    IP_ADDRESS
}
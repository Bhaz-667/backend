package com.kalos.backend.util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;

/**
 * Politique de mot de passe du back-office. Pure, sans dépendance Spring.
 * La limite de 72 octets est celle de BCrypt, qui tronquerait silencieusement au-delà.
 */
public final class PasswordPolicy {

    public static final int MIN_LENGTH = 12;
    public static final int MAX_BYTES = 72;

    private PasswordPolicy() {
    }

    /** @return le motif de refus (message affichable), ou vide si le mot de passe est acceptable. */
    public static Optional<String> violation(String password, String email) {
        if (password == null || password.length() < MIN_LENGTH) {
            return Optional.of("Le mot de passe doit contenir au moins " + MIN_LENGTH + " caractères.");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return Optional.of("Le mot de passe est trop long (" + MAX_BYTES + " octets maximum).");
        }
        if (password.chars().noneMatch(Character::isLetter) || password.chars().noneMatch(Character::isDigit)) {
            return Optional.of("Le mot de passe doit contenir au moins une lettre et un chiffre.");
        }
        if (password.chars().distinct().count() < 5) {
            return Optional.of("Le mot de passe est trop répétitif.");
        }
        if (email != null) {
            String local = email.contains("@") ? email.substring(0, email.indexOf('@')) : email;
            if (local.length() >= 4 && password.toLowerCase(Locale.ROOT).contains(local.toLowerCase(Locale.ROOT))) {
                return Optional.of("Le mot de passe ne doit pas contenir l'identifiant de l'adresse e-mail.");
            }
        }
        return Optional.empty();
    }
}
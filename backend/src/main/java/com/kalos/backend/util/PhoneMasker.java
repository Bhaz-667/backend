package com.kalos.backend.util;

/** Masquage des numéros pour les vues liste et les rôles sans accès aux données de contact. */
public final class PhoneMasker {

    private PhoneMasker() {
    }

    /** +22890123456 -> "+228 90 ** ** 56". Autres formats : indicatif (3 chiffres) et 2 derniers chiffres conservés. */
    public static String mask(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String digits = phone.replaceAll("[^0-9]", "");
        if (digits.startsWith("228") && digits.length() == 11) {
            return "+228 " + digits.substring(3, 5) + " ** ** " + digits.substring(9, 11);
        }
        if (digits.length() < 7) {
            return "****";
        }
        String prefix = phone.trim().startsWith("+") ? "+" : "";
        return prefix + digits.substring(0, 3) + " " + "*".repeat(digits.length() - 5) + " " + digits.substring(digits.length() - 2);
    }
}
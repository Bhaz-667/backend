package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Base64;

/** Pas de @ToString/@Data : cette classe contient des secrets et ne doit jamais être affichable. */
@Component
@ConfigurationProperties(prefix = "kalos.admin")
@Getter
@Setter
public class AdminSecurityProperties {

    private String jwtSecretBase64;
    private String totpEncryptionKeyBase64;
    private String issuer = "kalos-backoffice";
    private String totpIssuerName = "KALOS Admin";
    private Duration accessTokenTtl = Duration.ofMinutes(15);
    private Duration refreshTokenTtl = Duration.ofHours(8);
    private Duration enrollmentTokenTtl = Duration.ofMinutes(10);
    /** Les refresh tokens expirés sont conservés ce délai avant suppression (traçabilité, détection de réutilisation). */
    private Duration refreshTokenRetention = Duration.ofDays(7);
    private int maxFailedAttempts = 5;
    private Duration lockDuration = Duration.ofMinutes(15);
    private int totpWindow = 1;
    private Bootstrap bootstrap = new Bootstrap();

    @Getter
    @Setter
    public static class Bootstrap {
        private String email;
        private String password;

        public boolean isConfigured() {
            return email != null && !email.isBlank() && password != null && !password.isBlank();
        }
    }

    public byte[] jwtSecretBytes() {
        return decode("KALOS_ADMIN_JWT_SECRET", jwtSecretBase64, 32, false);
    }

    public byte[] totpEncryptionKeyBytes() {
        return decode("KALOS_ADMIN_TOTP_ENCRYPTION_KEY", totpEncryptionKeyBase64, 32, true);
    }

    /** Échoue au démarrage avec un message explicite, sans jamais reproduire la valeur fournie. */
    private static byte[] decode(String envName, String value, int minBytes, boolean exact) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("Variable d'environnement obligatoire manquante : " + envName);
        }
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(value.trim());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(envName + " n'est pas du Base64 valide");
        }
        if (exact ? bytes.length != minBytes : bytes.length < minBytes) {
            throw new IllegalStateException(envName + " doit faire " + (exact ? "exactement " : "au moins ")
                    + minBytes + " octets une fois décodée");
        }
        return bytes;
    }
}
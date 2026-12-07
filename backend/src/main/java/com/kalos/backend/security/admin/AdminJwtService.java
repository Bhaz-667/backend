package com.kalos.backend.security.admin;

import com.kalos.backend.config.AdminSecurityProperties;
import com.kalos.backend.entity.AdminUser;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtIssuerValidator;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Émission et validation des JWT du back-office (HS256, secret issu de l'environnement). Volontairement PAS exposé
 * comme bean JwtDecoder : cela ne doit pas influencer la chaîne par défaut ni l'auto-configuration Spring Boot.
 */
@Component
public class AdminJwtService {

    public static final String CLAIM_TYPE = "typ";
    public static final String TYPE_ACCESS = "access";
    public static final String TYPE_ENROLLMENT = "enroll";

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;
    private final AdminSecurityProperties properties;
    private final Clock clock;

    public AdminJwtService(AdminSecurityProperties properties, Clock clock) {
        this.properties = properties;
        this.clock = clock;
        SecretKey key = new SecretKeySpec(properties.jwtSecretBytes(), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        NimbusJwtDecoder nimbus = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        // Tolérance d'horloge de 5 s (la valeur par défaut de Nimbus est 60 s, trop large pour un jeton de 15 min).
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(Duration.ofSeconds(5)),
                new JwtIssuerValidator(properties.getIssuer())));
        this.decoder = nimbus;
    }

    public JwtDecoder decoder() {
        return decoder;
    }

    public IssuedToken issueAccessToken(AdminUser admin) {
        JwtClaimsSet.Builder claims = base(admin, TYPE_ACCESS, properties.getAccessTokenTtl())
                .claim("email", admin.getEmail())
                .claim("roles", admin.getRoles().stream().map(Enum::name).sorted().toList());
        return encode(claims, properties.getAccessTokenTtl());
    }

    public IssuedToken issueEnrollmentToken(AdminUser admin) {
        return encode(base(admin, TYPE_ENROLLMENT, properties.getEnrollmentTokenTtl()), properties.getEnrollmentTokenTtl());
    }

    private JwtClaimsSet.Builder base(AdminUser admin, String type, Duration ttl) {
        Instant now = Instant.now(clock);
        return JwtClaimsSet.builder()
                .issuer(properties.getIssuer())
                .subject(admin.getId().toString())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .id(UUID.randomUUID().toString())
                .claim(CLAIM_TYPE, type);
    }

    private IssuedToken encode(JwtClaimsSet.Builder claims, Duration ttl) {
        JwtClaimsSet set = claims.build();
        String value = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), set))
                .getTokenValue();
        return new IssuedToken(value, set.getExpiresAt());
    }
}
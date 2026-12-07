package com.kalos.backend.security.admin;

import com.kalos.backend.entity.AdminUser;
import com.kalos.backend.repository.AdminUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.stereotype.Component;
import org.springframework.security.authentication.AbstractAuthenticationToken;

import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Transforme un JWT valide (signature, expiration, émetteur) en authentification, en relisant le compte en base :
 * compte suspendu, mot de passe changé après l'émission, ou type de jeton incohérent avec l'état du compte => 401.
 * Les rôles viennent de la base, jamais du jeton.
 */
@Component
@RequiredArgsConstructor
public class AdminJwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    private final AdminUserRepository adminUserRepository;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        AdminUser admin = adminUserRepository.findById(parseSubject(jwt))
                .orElseThrow(() -> invalid("Compte introuvable"));

        if (!admin.isActive()) {
            throw invalid("Compte inactif");
        }
        if (admin.getPasswordChangedAt() != null && jwt.getIssuedAt() != null
                && jwt.getIssuedAt().isBefore(admin.getPasswordChangedAt().truncatedTo(ChronoUnit.SECONDS))) {
            throw invalid("Jeton antérieur au dernier changement de mot de passe");
        }

        String type = jwt.getClaimAsString(AdminJwtService.CLAIM_TYPE);
        if (AdminJwtService.TYPE_ACCESS.equals(type)) {
            if (!admin.isTotpEnrolled()) {
                throw invalid("TOTP non enrôlé");
            }
            List<GrantedAuthority> authorities = admin.getRoles().stream()
                    .map(role -> (GrantedAuthority) new SimpleGrantedAuthority("ROLE_" + role.name()))
                    .toList();
            return new AdminAuthenticationToken(
                    new AdminPrincipal(admin.getId(), admin.getEmail(), Set.copyOf(admin.getRoles())), authorities);
        }
        if (AdminJwtService.TYPE_ENROLLMENT.equals(type)) {
            if (admin.isTotpEnrolled()) {
                throw invalid("TOTP déjà enrôlé");
            }
            return new AdminAuthenticationToken(
                    new AdminPrincipal(admin.getId(), admin.getEmail(), Set.of()),
                    List.of(new SimpleGrantedAuthority(AdminAuthorities.TOTP_ENROLLMENT)));
        }
        throw invalid("Type de jeton inconnu");
    }

    private UUID parseSubject(Jwt jwt) {
        try {
            return UUID.fromString(jwt.getSubject());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw invalid("Sujet invalide");
        }
    }

    private AuthenticationException invalid(String reason) {
        return new InvalidBearerTokenException(reason);
    }
}
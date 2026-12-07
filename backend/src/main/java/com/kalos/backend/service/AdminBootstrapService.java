package com.kalos.backend.service;

import com.kalos.backend.config.AdminSecurityProperties;
import com.kalos.backend.entity.AdminUser;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AdminStatus;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.repository.AdminUserRepository;
import com.kalos.backend.util.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Crée le tout premier SUPER_ADMIN depuis l'environnement, UNIQUEMENT si la table admin_users est vide.
 * Jamais de mot de passe ni de hash dans les journaux ou l'audit.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapService {

    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final String SYSTEM_ACTOR = "system:bootstrap";

    private final AdminUserRepository adminUserRepository;
    private final AdminSecurityProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final AdminAuditService auditService;
    private final Clock clock;

    @Transactional
    public void bootstrapIfNeeded() {
        AdminSecurityProperties.Bootstrap config = properties.getBootstrap();
        long existing = adminUserRepository.count();

        if (existing > 0) {
            if (config.isConfigured()) {
                log.info("Bootstrap admin ignoré : des administrateurs existent déjà. "
                    + "Retirez KALOS_ADMIN_BOOTSTRAP_PASSWORD de l'environnement.");
            }
            return;
        }
        if (!config.isConfigured()) {
            log.warn("Aucun administrateur en base et aucune variable de bootstrap : le back-office est inaccessible. "
                + "Définissez KALOS_ADMIN_BOOTSTRAP_EMAIL et KALOS_ADMIN_BOOTSTRAP_PASSWORD.");
            return;
        }

        String email = config.getEmail().trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(email).matches()) {
            throw new IllegalStateException("KALOS_ADMIN_BOOTSTRAP_EMAIL n'est pas une adresse e-mail valide");
        }
        // Arrêt du démarrage plutôt que création d'un compte privilégié avec un mot de passe faible.
        PasswordPolicy.violation(config.getPassword(), email).ifPresent(reason -> {
            throw new IllegalStateException("KALOS_ADMIN_BOOTSTRAP_PASSWORD refusé : " + reason);
        });

        AdminUser admin = AdminUser.builder()
            .fullName("Administrateur principal")
            .email(email)
            .passwordHash(passwordEncoder.encode(config.getPassword()))
            .status(AdminStatus.ACTIVE)
            .passwordChangedAt(Instant.now(clock))
            .build();
        admin.getRoles().add(AdminRole.SUPER_ADMIN);
        admin = adminUserRepository.saveAndFlush(admin);

        auditService.record(new AuditEntry(null, SYSTEM_ACTOR, AuditActionType.ADMIN_CREATED, AuditOutcome.SUCCESS,
            "ADMIN_USER", admin.getId().toString(), null,
            Map.of("email", email, "roles", List.of(AdminRole.SUPER_ADMIN.name())),
            "Bootstrap depuis l'environnement", null));
        log.info("Premier SUPER_ADMIN créé (id={}). Enrôlez son TOTP dès maintenant, puis retirez "
            + "KALOS_ADMIN_BOOTSTRAP_PASSWORD de l'environnement.", admin.getId());
    }
}
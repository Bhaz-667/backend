package com.kalos.backend.service.impl;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminUserResponse;
import com.kalos.backend.dto.admin.ChangeRolesRequest;
import com.kalos.backend.dto.admin.CreateAdminRequest;
import com.kalos.backend.entity.AdminUser;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AdminStatus;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.exception.AdminAccountException;
import com.kalos.backend.exception.AdminSecurityException;
import com.kalos.backend.repository.AdminRefreshTokenRepository;
import com.kalos.backend.repository.AdminUserRepository;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.service.AdminAccountService;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.util.LastSuperAdminRule;
import com.kalos.backend.util.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Chaque opération : verrou(s) pessimiste(s), garde-fou, mutation, trace d'audit dans la MÊME transaction.
 * Ordre de verrouillage constant : (1) tous les SUPER_ADMIN actifs, (2) le compte cible. Les valeurs d'audit sont
 * construites champ par champ : l'entité AdminUser n'est JAMAIS sérialisée (hash et secret TOTP).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAccountServiceImpl implements AdminAccountService {

    private static final String TARGET = "ADMIN_USER";
    private static final int MAX_PAGE_SIZE = 100;

    private final AdminUserRepository adminUserRepository;
    private final AdminRefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AdminAuditService auditService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public AdminPage<AdminUserResponse> list(int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<AdminUser> result = adminUserRepository.findAll(pageable);
        return AdminPage.from(result, AdminUserResponse::from);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminUserResponse get(UUID id) {
        return AdminUserResponse.from(adminUserRepository.findById(id).orElseThrow(AdminAccountException::notFound));
    }

    // =====================================================================
    // Création
    // =====================================================================

    @Override
    @Transactional
    public AdminUserResponse create(AdminPrincipal actor, CreateAdminRequest request, AdminRequestContext ctx) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        PasswordPolicy.violation(request.initialPassword(), email).ifPresent(reason -> {
            throw AdminSecurityException.weakPassword(reason);
        });
        if (adminUserRepository.existsByEmailIgnoreCase(email)) {
            throw AdminAccountException.emailAlreadyUsed();
        }

        AdminUser admin = AdminUser.builder()
                .fullName(request.fullName().trim())
                .email(email)
                .passwordHash(passwordEncoder.encode(request.initialPassword()))
                .status(AdminStatus.ACTIVE)
                .passwordChangedAt(Instant.now(clock))
                .build();
        admin.getRoles().addAll(request.roles());

        try {
            admin = adminUserRepository.saveAndFlush(admin);
        } catch (DataIntegrityViolationException e) {
            // Course sur l'index unique lower(email) entre deux créations simultanées.
            throw AdminAccountException.emailAlreadyUsed();
        }

        auditService.record(AuditEntry.of(actor, AuditActionType.ADMIN_CREATED, AuditOutcome.SUCCESS, TARGET,
                admin.getId().toString(), null, snapshot(admin), null, ctx));
        return AdminUserResponse.from(admin);
    }

    // =====================================================================
    // Rôles et suspension : protégés par le garde-fou du dernier SUPER_ADMIN
    // =====================================================================

    @Override
    @Transactional
    public AdminUserResponse changeRoles(AdminPrincipal actor, UUID id, ChangeRolesRequest request, AdminRequestContext ctx) {
        Set<UUID> activeSuperAdminIds = lockSuperAdminsFirst();
        AdminUser target = lockTarget(id);

        Set<AdminRole> newRoles = EnumSet.copyOf(request.roles());
        if (newRoles.equals(target.getRoles())) {
            return AdminUserResponse.from(target); // aucun changement : ni écriture ni trace
        }

        boolean remainsActiveSuperAdmin = target.isActive() && newRoles.contains(AdminRole.SUPER_ADMIN);
        guardLastSuperAdmin(activeSuperAdminIds, actor, target, remainsActiveSuperAdmin,
                AuditActionType.ADMIN_ROLES_CHANGED, request.reason(), ctx);

        Map<String, Object> before = snapshot(target);
        target.getRoles().retainAll(newRoles);
        target.getRoles().addAll(newRoles);

        auditService.record(AuditEntry.of(actor, AuditActionType.ADMIN_ROLES_CHANGED, AuditOutcome.SUCCESS, TARGET,
                id.toString(), before, snapshot(target), request.reason(), ctx));
        return AdminUserResponse.from(target);
    }

    @Override
    @Transactional
    public AdminUserResponse suspend(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx) {
        Set<UUID> activeSuperAdminIds = lockSuperAdminsFirst();
        AdminUser target = lockTarget(id);
        if (target.getStatus() == AdminStatus.SUSPENDED) {
            throw AdminAccountException.alreadySuspended();
        }
        guardLastSuperAdmin(activeSuperAdminIds, actor, target, false, AuditActionType.ADMIN_SUSPENDED, reason, ctx);

        Map<String, Object> before = snapshot(target);
        target.setStatus(AdminStatus.SUSPENDED);
        refreshTokenRepository.revokeAllForAdmin(id, Instant.now(clock));

        auditService.record(AuditEntry.of(actor, AuditActionType.ADMIN_SUSPENDED, AuditOutcome.SUCCESS, TARGET,
                id.toString(), before, snapshot(target), reason, ctx));
        return AdminUserResponse.from(target);
    }

    // =====================================================================
    // Autres opérations (n'affectent pas le nombre de SUPER_ADMIN actifs, hors réactivation)
    // =====================================================================

    @Override
    @Transactional
    public AdminUserResponse reactivate(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx) {
        AdminUser target = lockTarget(id);
        Map<String, Object> before = snapshot(target);
        target.setStatus(AdminStatus.ACTIVE);
        target.setFailedLoginAttempts(0);
        target.setLockedUntil(null);

        auditService.record(AuditEntry.of(actor, AuditActionType.ADMIN_REACTIVATED, AuditOutcome.SUCCESS, TARGET,
                id.toString(), before, snapshot(target), reason, ctx));
        return AdminUserResponse.from(target);
    }

    @Override
    @Transactional
    public AdminUserResponse resetTotp(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx) {
        AdminUser target = lockTarget(id);
        Map<String, Object> before = snapshot(target);
        target.setTotpEnrolled(false);
        target.setTotpSecretEncrypted(null);
        target.setLastTotpStep(null);
        refreshTokenRepository.revokeAllForAdmin(id, Instant.now(clock));

        auditService.record(AuditEntry.of(actor, AuditActionType.TOTP_RESET, AuditOutcome.SUCCESS, TARGET,
                id.toString(), before, snapshot(target), reason, ctx));
        return AdminUserResponse.from(target);
    }

    @Override
    @Transactional
    public AdminUserResponse resetPassword(AdminPrincipal actor, UUID id, String newPassword, String reason,
                                           AdminRequestContext ctx) {
        AdminUser target = lockTarget(id);
        PasswordPolicy.violation(newPassword, target.getEmail()).ifPresent(violation -> {
            throw AdminSecurityException.weakPassword(violation);
        });

        Instant now = Instant.now(clock);
        target.setPasswordHash(passwordEncoder.encode(newPassword));
        target.setPasswordChangedAt(now);   // invalide les access tokens émis avant
        target.setFailedLoginAttempts(0);
        target.setLockedUntil(null);
        refreshTokenRepository.revokeAllForAdmin(id, now);

        // Aucune valeur de mot de passe ni de hash dans la trace : seul l'événement est enregistré.
        auditService.record(AuditEntry.of(actor, AuditActionType.ADMIN_PASSWORD_RESET, AuditOutcome.SUCCESS, TARGET,
                id.toString(), null, null, reason, ctx));
        return AdminUserResponse.from(target);
    }

    // =====================================================================
    // Verrous et garde-fou
    // =====================================================================

    /** Étape 1 de l'ordre de verrouillage : un seul appel, qui retourne les identifiants des SUPER_ADMIN actifs verrouillés. */
    private Set<UUID> lockSuperAdminsFirst() {
        return adminUserRepository.lockActiveSuperAdmins().stream()
                .map(AdminUser::getId).collect(Collectors.toSet());
    }

    /** Étape 2 : la cible. Retourne l'instance déjà gérée si elle faisait partie des SUPER_ADMIN verrouillés. */
    private AdminUser lockTarget(UUID id) {
        return adminUserRepository.findByIdForUpdate(id).orElseThrow(AdminAccountException::notFound);
    }

    private void guardLastSuperAdmin(Set<UUID> activeSuperAdminIds, AdminPrincipal actor, AdminUser target,
                                     boolean remainsActiveSuperAdmin, AuditActionType attempted, String reason,
                                     AdminRequestContext ctx) {
        if (LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(activeSuperAdminIds, target.getId(), remainsActiveSuperAdmin)) {
            auditService.recordIndependent(AuditEntry.of(actor, attempted, AuditOutcome.DENIED, TARGET,
                    target.getId().toString(), snapshot(target), null,
                    "Refusé : dernier SUPER_ADMIN actif. Motif fourni : " + reason, ctx));
            throw AdminAccountException.lastSuperAdmin();
        }
    }

    /** Valeurs d'audit : liste blanche de champs non sensibles. */
    private Map<String, Object> snapshot(AdminUser u) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("email", u.getEmail());
        map.put("fullName", u.getFullName());
        map.put("status", u.getStatus());
        map.put("roles", u.getRoles().stream().map(Enum::name).sorted().toList());
        map.put("totpEnrolled", u.isTotpEnrolled());
        return map;
    }
}
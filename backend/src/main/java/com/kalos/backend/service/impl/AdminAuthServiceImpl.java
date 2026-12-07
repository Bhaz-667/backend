package com.kalos.backend.service.impl;

import com.kalos.backend.config.AdminSecurityProperties;
import com.kalos.backend.dto.admin.AdminProfileResponse;
import com.kalos.backend.dto.admin.LoginRequest;
import com.kalos.backend.dto.admin.LoginResponse;
import com.kalos.backend.dto.admin.TokenResponse;
import com.kalos.backend.dto.admin.TotpEnrollmentResponse;
import com.kalos.backend.entity.AdminRefreshToken;
import com.kalos.backend.entity.AdminUser;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.exception.AdminSecurityException;
import com.kalos.backend.exception.KalosBusinessException;
import com.kalos.backend.repository.AdminRefreshTokenRepository;
import com.kalos.backend.repository.AdminUserRepository;
import com.kalos.backend.security.admin.AdminJwtService;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.security.admin.IssuedToken;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AdminAuthService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.util.AesGcmSecretCipher;
import com.kalos.backend.util.PasswordPolicy;
import com.kalos.backend.util.TotpUtil;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * Règles de verrouillage : les méthodes qui comptent des échecs sont @Transactional(noRollbackFor =
 * KalosBusinessException) afin que le compteur et le verrouillage soient VALIDÉS même quand l'appel se termine par
 * une exception 401. Les traces d'échec passent en REQUIRES_NEW. Ordre de verrouillage constant : utilisateur, puis
 * token (aucun interblocage possible avec les révocations en masse).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAuthServiceImpl implements AdminAuthService {

    private static final String BEARER = "Bearer";
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AdminUserRepository adminUserRepository;
    private final AdminRefreshTokenRepository refreshTokenRepository;
    private final AdminJwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AesGcmSecretCipher totpCipher;
    private final AdminAuditService auditService;
    private final AdminSecurityProperties properties;
    private final Clock clock;

    /** Hash factice : un compte inconnu coûte le même temps de calcul BCrypt qu'un compte existant. */
    private String dummyHash;

    @PostConstruct
    void initDummyHash() {
        dummyHash = passwordEncoder.encode("kalos-timing-equalizer-" + UUID.randomUUID());
    }

    // =====================================================================
    // Connexion
    // =====================================================================

    @Override
    @Transactional(noRollbackFor = KalosBusinessException.class)
    public LoginResponse login(LoginRequest request, AdminRequestContext ctx) {
        Instant now = Instant.now(clock);
        String email = normalizeEmail(request.email());

        AdminUser admin = adminUserRepository.findByEmailForUpdate(email).orElse(null);
        if (admin == null) {
            passwordEncoder.matches(request.password(), dummyHash);
            auditService.recordIndependent(AuditEntry.anonymous(email, AuditActionType.LOGIN_FAILURE,
                AuditOutcome.DENIED, "UNKNOWN_ACCOUNT", ctx));
            throw AdminSecurityException.invalidCredentials();
        }

        boolean passwordOk = passwordEncoder.matches(request.password(), admin.getPasswordHash());

        if (admin.isLocked(now)) {
            auditFailure(admin, "ACCOUNT_LOCKED", ctx);
            throw AdminSecurityException.invalidCredentials();
        }
        if (!passwordOk) {
            registerFailure(admin, now, ctx, "BAD_PASSWORD");
            throw AdminSecurityException.invalidCredentials();
        }
        if (!admin.isActive()) {
            auditFailure(admin, "ACCOUNT_SUSPENDED", ctx);
            throw AdminSecurityException.invalidCredentials();
        }

        if (!admin.isTotpEnrolled()) {
            IssuedToken enrollment = jwtService.issueEnrollmentToken(admin);
            auditService.record(entry(admin, AuditActionType.LOGIN_SUCCESS, AuditOutcome.SUCCESS,
                "PASSWORD_OK_TOTP_ENROLLMENT_REQUIRED", ctx));
            return LoginResponse.enrollmentRequired(enrollment.value(), enrollment.expiresAt());
        }

        if (request.totpCode() == null || request.totpCode().isBlank()) {
            return LoginResponse.totpRequired();
        }

        long step = verifyTotp(admin, request.totpCode(), now);
        if (!isFreshStep(admin, step)) {
            registerFailure(admin, now, ctx, "BAD_TOTP");
            throw AdminSecurityException.invalidCredentials();
        }

        admin.setLastTotpStep(step);
        completeLogin(admin, now, ctx);
        TokenResponse tokens = openSession(admin, UUID.randomUUID(), now.plus(properties.getRefreshTokenTtl()), ctx);
        auditService.record(entry(admin, AuditActionType.LOGIN_SUCCESS, AuditOutcome.SUCCESS, null, ctx));
        return LoginResponse.authenticated(tokens);
    }

    // =====================================================================
    // Refresh (rotation + détection de réutilisation)
    // =====================================================================

    @Override
    @Transactional(noRollbackFor = KalosBusinessException.class)
    public TokenResponse refresh(String rawToken, AdminRequestContext ctx) {
        Instant now = Instant.now(clock);
        String hash = sha256(rawToken);

        // Lecture sans verrou pour connaître le compte, puis verrou utilisateur AVANT verrou token.
        AdminRefreshToken probe = refreshTokenRepository.findByTokenHash(hash)
            .orElseThrow(AdminSecurityException::invalidRefreshToken);
        AdminUser admin = adminUserRepository.findByIdForUpdate(probe.getAdminUserId())
            .orElseThrow(AdminSecurityException::invalidRefreshToken);
        AdminRefreshToken token = refreshTokenRepository.findByTokenHashForUpdate(hash)
            .orElseThrow(AdminSecurityException::invalidRefreshToken);

        if (token.getRevokedAt() != null) {
            if (token.getReplacedById() != null) {
                // Un token déjà roté revient : vol probable. Toute la famille de session est révoquée.
                refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
                auditService.recordIndependent(entry(admin, AuditActionType.TOKEN_REUSE_DETECTED,
                    AuditOutcome.DENIED, "Réutilisation d'un refresh token : session révoquée", ctx));
            }
            throw AdminSecurityException.invalidRefreshToken();
        }
        if (!token.getExpiresAt().isAfter(now)) {
            throw AdminSecurityException.invalidRefreshToken();
        }
        if (!admin.isActive() || !admin.isTotpEnrolled()) {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), now);
            throw AdminSecurityException.invalidRefreshToken();
        }

        // Expiration ABSOLUE : le token suivant hérite de l'échéance du précédent (8 h depuis la connexion).
        NewRefreshToken next = newRefreshToken(admin, token.getFamilyId(), token.getExpiresAt(), ctx);
        token.setRevokedAt(now);
        token.setReplacedById(next.entity().getId());
        return tokenResponse(jwtService.issueAccessToken(admin), next);
    }

    @Override
    @Transactional
    public void logout(String rawToken, AdminRequestContext ctx) {
        refreshTokenRepository.findByTokenHash(sha256(rawToken)).ifPresent(token -> {
            refreshTokenRepository.revokeFamily(token.getFamilyId(), Instant.now(clock));
            adminUserRepository.findById(token.getAdminUserId()).ifPresent(admin ->
                auditService.record(entry(admin, AuditActionType.LOGOUT, AuditOutcome.SUCCESS, null, ctx)));
        });
    }

    @Override
    @Transactional
    public void logoutAll(AdminPrincipal actor, AdminRequestContext ctx) {
        refreshTokenRepository.revokeAllForAdmin(actor.id(), Instant.now(clock));
        auditService.record(AuditEntry.of(actor, AuditActionType.LOGOUT, AuditOutcome.SUCCESS,
            "ADMIN_USER", actor.id().toString(), null, null, "Toutes les sessions", ctx));
    }

    // =====================================================================
    // Enrôlement TOTP
    // =====================================================================

    @Override
    @Transactional
    public TotpEnrollmentResponse beginTotpEnrollment(AdminPrincipal actor) {
        AdminUser admin = lockActive(actor.id());
        if (admin.isTotpEnrolled()) {
            throw AdminSecurityException.totpAlreadyEnrolled();
        }
        // Un nouveau secret remplace tout secret provisoire précédent (l'enrôlement n'est pas encore confirmé).
        String secret = TotpUtil.generateSecret();
        admin.setTotpSecretEncrypted(totpCipher.encrypt(secret, admin.getId().toString()));
        return new TotpEnrollmentResponse(secret,
            TotpUtil.buildOtpAuthUri(properties.getTotpIssuerName(), admin.getEmail(), secret));
    }

    @Override
    @Transactional(noRollbackFor = KalosBusinessException.class)
    public TokenResponse confirmTotpEnrollment(AdminPrincipal actor, String code, AdminRequestContext ctx) {
        Instant now = Instant.now(clock);
        AdminUser admin = lockActive(actor.id());
        if (admin.isTotpEnrolled()) {
            throw AdminSecurityException.totpAlreadyEnrolled();
        }
        if (admin.getTotpSecretEncrypted() == null) {
            throw AdminSecurityException.totpEnrollmentNotStarted();
        }
        if (admin.isLocked(now)) {
            auditFailure(admin, "ACCOUNT_LOCKED", ctx);
            throw AdminSecurityException.invalidCredentials();
        }

        long step = verifyTotp(admin, code, now);
        if (!isFreshStep(admin, step)) {
            registerFailure(admin, now, ctx, "BAD_TOTP_ENROLLMENT");
            throw AdminSecurityException.invalidCredentials();
        }

        admin.setTotpEnrolled(true);
        admin.setLastTotpStep(step);
        completeLogin(admin, now, ctx);
        TokenResponse tokens = openSession(admin, UUID.randomUUID(), now.plus(properties.getRefreshTokenTtl()), ctx);
        auditService.record(entry(admin, AuditActionType.TOTP_ENROLLED, AuditOutcome.SUCCESS, null, ctx));
        auditService.record(entry(admin, AuditActionType.LOGIN_SUCCESS, AuditOutcome.SUCCESS, "AFTER_ENROLLMENT", ctx));
        return tokens;
    }

    // =====================================================================
    // Mot de passe et profil
    // =====================================================================

    @Override
    @Transactional(noRollbackFor = KalosBusinessException.class)
    public void changePassword(AdminPrincipal actor, String currentPassword, String newPassword, AdminRequestContext ctx) {
        Instant now = Instant.now(clock);
        AdminUser admin = lockActive(actor.id());

        if (!passwordEncoder.matches(currentPassword, admin.getPasswordHash())) {
            registerFailure(admin, now, ctx, "BAD_CURRENT_PASSWORD");
            throw AdminSecurityException.invalidCredentials();
        }
        PasswordPolicy.violation(newPassword, admin.getEmail()).ifPresent(reason -> {
            throw AdminSecurityException.weakPassword(reason);
        });
        if (passwordEncoder.matches(newPassword, admin.getPasswordHash())) {
            throw AdminSecurityException.weakPassword("Le nouveau mot de passe doit différer de l'actuel.");
        }

        admin.setPasswordHash(passwordEncoder.encode(newPassword));
        admin.setPasswordChangedAt(now);
        // Sessions existantes : refresh tokens révoqués ici, access tokens invalidés par passwordChangedAt.
        refreshTokenRepository.revokeAllForAdmin(admin.getId(), now);
        auditService.record(entry(admin, AuditActionType.PASSWORD_CHANGED, AuditOutcome.SUCCESS, null, ctx));
    }

    @Override
    @Transactional(readOnly = true)
    public AdminProfileResponse me(AdminPrincipal actor) {
        AdminUser admin = adminUserRepository.findById(actor.id()).orElseThrow(AdminSecurityException::invalidCredentials);
        return new AdminProfileResponse(admin.getId(), admin.getEmail(), admin.getFullName(),
            Set.copyOf(admin.getRoles()), admin.isTotpEnrolled(), admin.getLastLoginAt());
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private AdminUser lockActive(UUID id) {
        AdminUser admin = adminUserRepository.findByIdForUpdate(id).orElseThrow(AdminSecurityException::invalidCredentials);
        if (!admin.isActive()) {
            throw AdminSecurityException.invalidCredentials();
        }
        return admin;
    }

    private long verifyTotp(AdminUser admin, String code, Instant now) {
        String secret = totpCipher.decrypt(admin.getTotpSecretEncrypted(), admin.getId().toString());
        return TotpUtil.verify(secret, code, now.toEpochMilli(), properties.getTotpWindow());
    }

    /** Valide (>= 0) et strictement postérieur au dernier pas accepté : un même code ne sert qu'une fois. */
    private boolean isFreshStep(AdminUser admin, long step) {
        return step >= 0 && (admin.getLastTotpStep() == null || step > admin.getLastTotpStep());
    }

    private void registerFailure(AdminUser admin, Instant now, AdminRequestContext ctx, String reason) {
        int attempts = admin.getFailedLoginAttempts() + 1;
        admin.setFailedLoginAttempts(attempts);
        String detail = reason + " (échec n°" + attempts + ")";
        if (attempts >= properties.getMaxFailedAttempts()) {
            Instant until = now.plus(properties.getLockDuration());
            admin.setLockedUntil(until);
            detail += " ; compte verrouillé jusqu'à " + until;
            log.warn("Compte admin verrouillé après {} échecs (id={})", attempts, admin.getId());
        }
        auditService.recordIndependent(entry(admin, AuditActionType.LOGIN_FAILURE, AuditOutcome.DENIED, detail, ctx));
    }

    private void auditFailure(AdminUser admin, String reason, AdminRequestContext ctx) {
        auditService.recordIndependent(entry(admin, AuditActionType.LOGIN_FAILURE, AuditOutcome.DENIED, reason, ctx));
    }

    private void completeLogin(AdminUser admin, Instant now, AdminRequestContext ctx) {
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        admin.setLastLoginAt(now);
        admin.setLastLoginIp(ctx == null ? null : ctx.ipAddress());
    }

    private TokenResponse openSession(AdminUser admin, UUID familyId, Instant refreshExpiresAt, AdminRequestContext ctx) {
        NewRefreshToken refresh = newRefreshToken(admin, familyId, refreshExpiresAt, ctx);
        return tokenResponse(jwtService.issueAccessToken(admin), refresh);
    }

    private NewRefreshToken newRefreshToken(AdminUser admin, UUID familyId, Instant expiresAt, AdminRequestContext ctx) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        AdminRefreshToken entity = refreshTokenRepository.save(AdminRefreshToken.builder()
            .adminUserId(admin.getId())
            .tokenHash(sha256(raw))
            .familyId(familyId)
            .expiresAt(expiresAt)
            .ipAddress(ctx == null ? null : ctx.ipAddress())
            .userAgent(ctx == null ? null : ctx.userAgent())
            .build());
        return new NewRefreshToken(raw, entity);
    }

    private TokenResponse tokenResponse(IssuedToken access, NewRefreshToken refresh) {
        return new TokenResponse(BEARER, access.value(), access.expiresAt(), refresh.raw(), refresh.entity().getExpiresAt());
    }

    private AuditEntry entry(AdminUser admin, AuditActionType type, AuditOutcome outcome, String reason, AdminRequestContext ctx) {
        return new AuditEntry(admin.getId(), admin.getEmail(), type, outcome, "ADMIN_USER",
            admin.getId().toString(), null, null, reason, ctx);
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponible", e);
        }
    }

    private record NewRefreshToken(String raw, AdminRefreshToken entity) {
        @Override
        public String toString() {
            return "NewRefreshToken[***]";
        }
    }
}
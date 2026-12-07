package com.kalos.backend.controller.admin;

import com.kalos.backend.dto.admin.AdminProfileResponse;
import com.kalos.backend.dto.admin.ChangePasswordRequest;
import com.kalos.backend.dto.admin.LoginRequest;
import com.kalos.backend.dto.admin.LoginResponse;
import com.kalos.backend.dto.admin.RefreshTokenRequest;
import com.kalos.backend.dto.admin.TokenResponse;
import com.kalos.backend.dto.admin.TotpConfirmRequest;
import com.kalos.backend.dto.admin.TotpEnrollmentResponse;
import com.kalos.backend.security.admin.AdminAuthorities;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.service.AdminAuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/auth")
@RequiredArgsConstructor
@Tag(name = "Back-office - Authentification", description = "Connexion, 2FA TOTP, refresh, mot de passe")
public class AdminAuthController {

    private final AdminAuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Connexion (mot de passe puis code TOTP)",
        description = "Réponse identique (401) pour tout échec d'identification. Premier appel sans totpCode : "
            + "TOTP_REQUIRED, ou ENROLLMENT_REQUIRED si le compte n'a pas encore de TOTP.")
    public LoginResponse login(@Valid @RequestBody LoginRequest request, HttpServletRequest http) {
        return authService.login(request, AdminRequestContext.from(http));
    }

    @PostMapping("/refresh")
    @Operation(summary = "Renouvelle les jetons (rotation ; réutilisation d'un ancien token = session révoquée)")
    public TokenResponse refresh(@Valid @RequestBody RefreshTokenRequest request, HttpServletRequest http) {
        return authService.refresh(request.refreshToken(), AdminRequestContext.from(http));
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Révoque la session du refresh token fourni")
    public void logout(@Valid @RequestBody RefreshTokenRequest request, HttpServletRequest http) {
        authService.logout(request.refreshToken(), AdminRequestContext.from(http));
    }

    @PostMapping("/logout-all")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Révoque toutes les sessions de l'administrateur connecté")
    public void logoutAll(@AuthenticationPrincipal AdminPrincipal principal, HttpServletRequest http) {
        authService.logoutAll(principal, AdminRequestContext.from(http));
    }

    @PostMapping("/totp/enroll/begin")
    @PreAuthorize(AdminAuthorities.ENROLLMENT)
    @Operation(summary = "Démarre l'enrôlement TOTP (jeton d'enrôlement requis)")
    public TotpEnrollmentResponse beginEnrollment(@AuthenticationPrincipal AdminPrincipal principal) {
        return authService.beginTotpEnrollment(principal);
    }

    @PostMapping("/totp/enroll/confirm")
    @PreAuthorize(AdminAuthorities.ENROLLMENT)
    @Operation(summary = "Confirme l'enrôlement avec un premier code et ouvre la session")
    public TokenResponse confirmEnrollment(@AuthenticationPrincipal AdminPrincipal principal,
                                           @Valid @RequestBody TotpConfirmRequest request, HttpServletRequest http) {
        return authService.confirmTotpEnrollment(principal, request.code(), AdminRequestContext.from(http));
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Change le mot de passe ; toutes les sessions sont révoquées (reconnexion requise)")
    public void changePassword(@AuthenticationPrincipal AdminPrincipal principal,
                               @Valid @RequestBody ChangePasswordRequest request, HttpServletRequest http) {
        authService.changePassword(principal, request.currentPassword(), request.newPassword(),
            AdminRequestContext.from(http));
    }

    @GetMapping("/me")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Profil et rôles de l'administrateur connecté")
    public AdminProfileResponse me(@AuthenticationPrincipal AdminPrincipal principal) {
        return authService.me(principal);
    }
}
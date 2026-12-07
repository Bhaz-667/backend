package com.kalos.backend.service;

import com.kalos.backend.dto.admin.AdminProfileResponse;
import com.kalos.backend.dto.admin.LoginRequest;
import com.kalos.backend.dto.admin.LoginResponse;
import com.kalos.backend.dto.admin.TokenResponse;
import com.kalos.backend.dto.admin.TotpEnrollmentResponse;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;

public interface AdminAuthService {

    LoginResponse login(LoginRequest request, AdminRequestContext context);

    TokenResponse refresh(String refreshToken, AdminRequestContext context);

    /** Idempotent : un token inconnu ne produit aucune erreur (pas d'information donnée à un tiers). */
    void logout(String refreshToken, AdminRequestContext context);

    void logoutAll(AdminPrincipal actor, AdminRequestContext context);

    TotpEnrollmentResponse beginTotpEnrollment(AdminPrincipal actor);

    TokenResponse confirmTotpEnrollment(AdminPrincipal actor, String code, AdminRequestContext context);

    void changePassword(AdminPrincipal actor, String currentPassword, String newPassword, AdminRequestContext context);

    AdminProfileResponse me(AdminPrincipal actor);
}
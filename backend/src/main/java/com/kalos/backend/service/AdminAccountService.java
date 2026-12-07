package com.kalos.backend.service;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminUserResponse;
import com.kalos.backend.dto.admin.ChangeRolesRequest;
import com.kalos.backend.dto.admin.CreateAdminRequest;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;

import java.util.UUID;

/** Gestion des comptes du back-office. Réservé aux SUPER_ADMIN (appliqué au contrôleur). */
public interface AdminAccountService {

    AdminPage<AdminUserResponse> list(int page, int size);

    AdminUserResponse get(UUID id);

    AdminUserResponse create(AdminPrincipal actor, CreateAdminRequest request, AdminRequestContext ctx);

    AdminUserResponse changeRoles(AdminPrincipal actor, UUID id, ChangeRolesRequest request, AdminRequestContext ctx);

    AdminUserResponse suspend(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx);

    AdminUserResponse reactivate(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx);

    AdminUserResponse resetTotp(AdminPrincipal actor, UUID id, String reason, AdminRequestContext ctx);

    AdminUserResponse resetPassword(AdminPrincipal actor, UUID id, String newPassword, String reason, AdminRequestContext ctx);
}
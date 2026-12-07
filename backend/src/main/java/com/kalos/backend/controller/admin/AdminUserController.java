package com.kalos.backend.controller.admin;

import com.kalos.backend.dto.admin.AccountActionRequest;
import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminUserResponse;
import com.kalos.backend.dto.admin.ChangeRolesRequest;
import com.kalos.backend.dto.admin.CreateAdminRequest;
import com.kalos.backend.dto.admin.ResetPasswordRequest;
import com.kalos.backend.security.admin.AdminAuthorities;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.service.AdminAccountService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize(AdminAuthorities.ONLY_SUPER_ADMIN)
@Validated
@RequiredArgsConstructor
@Tag(name = "Back-office - Comptes administrateurs", description = "Réservé aux SUPER_ADMIN")
public class AdminUserController {

    private final AdminAccountService accountService;

    @GetMapping
    @Operation(summary = "Liste paginée des administrateurs (tri fixe : plus récents d'abord)")
    public AdminPage<AdminUserResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return accountService.list(page, size);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Détail d'un administrateur")
    public AdminUserResponse get(@PathVariable UUID id) {
        return accountService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Crée un administrateur",
        description = "Le TOTP est enrôlé par l'intéressé à sa première connexion.")
    public AdminUserResponse create(@AuthenticationPrincipal AdminPrincipal actor,
                                    @Valid @RequestBody CreateAdminRequest request, HttpServletRequest http) {
        return accountService.create(actor, request, AdminRequestContext.from(http));
    }

    @PutMapping("/{id}/roles")
    @Operation(summary = "Remplace les rôles d'un administrateur",
        description = "409 LAST_ACTIVE_SUPER_ADMIN si l'opération retire le dernier SUPER_ADMIN actif.")
    public AdminUserResponse changeRoles(@AuthenticationPrincipal AdminPrincipal actor, @PathVariable UUID id,
                                         @Valid @RequestBody ChangeRolesRequest request, HttpServletRequest http) {
        return accountService.changeRoles(actor, id, request, AdminRequestContext.from(http));
    }

    @PostMapping("/{id}/suspend")
    @Operation(summary = "Suspend un compte et révoque ses sessions",
        description = "409 LAST_ACTIVE_SUPER_ADMIN si le compte est le dernier SUPER_ADMIN actif.")
    public AdminUserResponse suspend(@AuthenticationPrincipal AdminPrincipal actor, @PathVariable UUID id,
                                     @Valid @RequestBody AccountActionRequest request, HttpServletRequest http) {
        return accountService.suspend(actor, id, request.reason(), AdminRequestContext.from(http));
    }

    @PostMapping("/{id}/reactivate")
    @Operation(summary = "Réactive un compte et lève un éventuel verrouillage")
    public AdminUserResponse reactivate(@AuthenticationPrincipal AdminPrincipal actor, @PathVariable UUID id,
                                        @Valid @RequestBody AccountActionRequest request, HttpServletRequest http) {
        return accountService.reactivate(actor, id, request.reason(), AdminRequestContext.from(http));
    }

    @PostMapping("/{id}/reset-totp")
    @Operation(summary = "Réinitialise le TOTP : l'administrateur devra le réenrôler à sa prochaine connexion")
    public AdminUserResponse resetTotp(@AuthenticationPrincipal AdminPrincipal actor, @PathVariable UUID id,
                                       @Valid @RequestBody AccountActionRequest request, HttpServletRequest http) {
        return accountService.resetTotp(actor, id, request.reason(), AdminRequestContext.from(http));
    }

    @PostMapping("/{id}/reset-password")
    @Operation(summary = "Définit un nouveau mot de passe (transmis hors bande) et révoque les sessions")
    public AdminUserResponse resetPassword(@AuthenticationPrincipal AdminPrincipal actor, @PathVariable UUID id,
                                           @Valid @RequestBody ResetPasswordRequest request, HttpServletRequest http) {
        return accountService.resetPassword(actor, id, request.newPassword(), request.reason(),
            AdminRequestContext.from(http));
    }
}
package com.kalos.backend.controller.admin;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.ConfigChangeResponse;
import com.kalos.backend.dto.admin.ConfigParameterResponse;
import com.kalos.backend.dto.admin.UpdateConfigRequest;
import com.kalos.backend.security.admin.AdminAuthorities;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.service.admin.AdminConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/config")
@Validated
@RequiredArgsConstructor
@Tag(name = "Back-office - Configuration", description = "Lecture : tous les rôles admin. Modification : SUPER_ADMIN uniquement. Liste blanche stricte.")
public class AdminConfigController {

    private static final String KEY = "^[A-Z][A-Z0-9_]{2,99}$";

    private final AdminConfigService configService;

    @GetMapping
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Paramètres administrables uniquement : valeur, type, bornes, description, dernière modification")
    public List<ConfigParameterResponse> list() {
        return configService.list();
    }

    @PatchMapping("/{key}")
    @PreAuthorize(AdminAuthorities.ONLY_SUPER_ADMIN)
    @Operation(summary = "Modifie un paramètre (motif obligatoire). 403 hors liste blanche, 400 si valeur invalide ou incohérente.")
    public ConfigParameterResponse update(@AuthenticationPrincipal AdminPrincipal actor,
                                          @PathVariable @Pattern(regexp = KEY) String key,
                                          @Valid @RequestBody UpdateConfigRequest request, HttpServletRequest http) {
        return configService.update(AdminCommandContext.from(actor, http), key, request);
    }

    @GetMapping("/{key}/history")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Historique immuable des modifications d'un paramètre (plus récent d'abord)")
    public AdminPage<ConfigChangeResponse> history(@PathVariable @Pattern(regexp = KEY) String key,
                                                   @RequestParam(defaultValue = "0") @Min(0) int page,
                                                   @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return configService.history(key, page, size);
    }
}
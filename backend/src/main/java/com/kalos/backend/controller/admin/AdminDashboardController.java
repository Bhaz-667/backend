package com.kalos.backend.controller.admin;

import com.kalos.backend.dto.admin.DashboardSummaryResponse;
import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.dto.admin.VolumeSeriesResponse;
import com.kalos.backend.security.admin.AdminAuthorities;
import com.kalos.backend.service.admin.AdminDashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
@Validated
@RequiredArgsConstructor
@PreAuthorize(AdminAuthorities.ANY_ADMIN)
@Tag(name = "Back-office - Dashboard", description = "Lecture seule, tous les rôles admin. Les devises XOF et USDT ne sont jamais additionnées.")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    @GetMapping("/summary")
    @Operation(summary = "KPIs 24h / 7j / 30j par devise, compteurs par statut, MANUAL_REVIEW, remboursements en attente, santé")
    public DashboardSummaryResponse summary() {
        return dashboardService.summary();
    }

    @GetMapping("/volumes")
    @Operation(summary = "Séries journalières de volumes et commissions (30 derniers jours par défaut, 90 jours maximum)")
    public VolumeSeriesResponse volumes(
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
        @RequestParam(defaultValue = "day") @Pattern(regexp = "^day$", message = "Seul groupBy=day est supporté") String groupBy) {
        return dashboardService.volumes(from, to, groupBy);
    }

    @GetMapping("/balances")
    @Operation(summary = "Soldes fournisseurs, engagements ouverts et alertes de solvabilité (cache de quelques secondes)")
    public ProviderBalancesResponse balances() {
        return dashboardService.balances();
    }
}
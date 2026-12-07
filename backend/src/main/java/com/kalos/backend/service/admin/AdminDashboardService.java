package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.DashboardSummaryResponse;
import com.kalos.backend.dto.admin.ProviderBalancesResponse;
import com.kalos.backend.dto.admin.VolumeSeriesResponse;

import java.time.LocalDate;

public interface AdminDashboardService {

    DashboardSummaryResponse summary();

    /** from/to optionnels (jours UTC, bornes incluses) : défaut = 30 derniers jours ; fenêtre maximale 90 jours. */
    VolumeSeriesResponse volumes(LocalDate from, LocalDate to, String groupBy);

    ProviderBalancesResponse balances();
}
package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.ConfigChangeResponse;
import com.kalos.backend.dto.admin.ConfigParameterResponse;
import com.kalos.backend.dto.admin.UpdateConfigRequest;
import com.kalos.backend.security.admin.AdminCommandContext;

import java.util.List;

public interface AdminConfigService {

    /** Uniquement les paramètres de la liste blanche. */
    List<ConfigParameterResponse> list();

    ConfigParameterResponse update(AdminCommandContext cmd, String key, UpdateConfigRequest request);

    AdminPage<ConfigChangeResponse> history(String key, int page, int size);
}
package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.ConfigChangeResponse;
import com.kalos.backend.dto.admin.ConfigParameterResponse;
import com.kalos.backend.dto.admin.UpdateConfigRequest;
import com.kalos.backend.entity.SystemConfigChange;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.exception.AdminConfigException;
import com.kalos.backend.repository.SystemConfigChangeRepository;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.service.SystemConfigEntry;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.util.ConfigRules;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Modification d'un paramètre : liste blanche stricte, validation typée et croisée sous verrou sur toutes les clés de
 * la liste blanche, écriture + historique immuable + audit dans UNE transaction. Les refus sont tracés (DENIED) dans
 * une transaction indépendante. Les valeurs de la liste blanche ne sont jamais secrètes : elles figurent en clair dans l'audit.
 */
@Service
@RequiredArgsConstructor
public class AdminConfigServiceImpl implements AdminConfigService {

    private static final String TARGET = "SYSTEM_CONFIG";
    private static final int MAX_PAGE_SIZE = 100;

    private final SystemConfigService systemConfigService;
    private final SystemConfigChangeRepository changeRepository;
    private final AdminAuditService auditService;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<ConfigParameterResponse> list() {
        Map<String, SystemConfigEntry> byKey = index(systemConfigService.findEntries(ConfigRules.DEFINITIONS.keySet()));
        return ConfigRules.DEFINITIONS.values().stream().map(def -> toResponse(def, byKey.get(def.key()))).toList();
    }

    @Override
    @Transactional
    public ConfigParameterResponse update(AdminCommandContext cmd, String key, UpdateConfigRequest request) {
        ConfigRules.Definition def = ConfigRules.definition(key).orElse(null);
        if (def == null) {
            deny(cmd, key, null, "CONFIG_KEY_NOT_ALLOWED", request.reason());
            throw AdminConfigException.keyNotAllowed();
        }

        Set<String> keys = ConfigRules.DEFINITIONS.keySet();
        Map<String, SystemConfigEntry> locked = index(systemConfigService.lockEntries(keys));
        SystemConfigEntry current = locked.get(key);
        if (current == null) {
            throw AdminConfigException.notConfigured(key);
        }
        Map<String, String> values = new HashMap<>();
        locked.forEach((k, v) -> values.put(k, v.value()));

        ConfigRules.Result result = ConfigRules.validate(key, request.value(), values::get);
        if (!result.valid()) {
            deny(cmd, key, request.value(), result.errorCode(), request.reason());
            throw AdminConfigException.rejected(result.errorCode(), result.message());
        }
        if (ConfigRules.sameValue(key, current.value(), result.normalizedValue())) {
            return toResponse(def, current);          // aucun changement : ni écriture, ni historique, ni trace
        }

        String oldValue = current.value();
        SystemConfigEntry applied = systemConfigService.applyValue(key, result.normalizedValue());
        changeRepository.save(SystemConfigChange.builder()
            .configKey(key).oldValue(oldValue).newValue(result.normalizedValue())
            .adminId(cmd.actor().id()).reason(request.reason().trim()).changedAt(Instant.now(clock)).build());

        Map<String, Object> before = new LinkedHashMap<>();
        before.put("key", key);
        before.put("value", oldValue);
        Map<String, Object> after = new LinkedHashMap<>();
        after.put("key", key);
        after.put("value", result.normalizedValue());
        after.put("correlationId", cmd.correlationId());
        auditService.record(AuditEntry.of(cmd.actor(), AuditActionType.UPDATE_CONFIG, AuditOutcome.SUCCESS, TARGET, key,
            before, after, request.reason(), cmd.request()));
        return toResponse(def, applied);
    }

    @Override
    @Transactional(readOnly = true)
    public AdminPage<ConfigChangeResponse> history(String key, int page, int size) {
        if (ConfigRules.definition(key).isEmpty()) {
            throw AdminConfigException.keyNotAllowed();
        }
        return AdminPage.from(changeRepository.findByConfigKeyOrderByChangedAtDesc(key,
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE))),
            c -> new ConfigChangeResponse(c.getId(), c.getConfigKey(), c.getOldValue(), c.getNewValue(),
                c.getAdminId(), c.getReason(), c.getChangedAt()));
    }

    // ---------------------------------------------------------------------

    private void deny(AdminCommandContext cmd, String key, String attemptedValue, String code, String reason) {
        Map<String, Object> attempted = new LinkedHashMap<>();
        attempted.put("key", key);
        attempted.put("rejectedBy", code);
        attempted.put("correlationId", cmd.correlationId());
        // La valeur tentée n'est conservée que pour une clé de la liste blanche (jamais pour une clé arbitraire :
        // un attaquant pourrait y glisser un secret et le faire écrire dans l'audit).
        if (ConfigRules.definition(key).isPresent() && attemptedValue != null) {
            attempted.put("attemptedValue", attemptedValue.length() > 30 ? attemptedValue.substring(0, 30) : attemptedValue);
        }
        auditService.recordIndependent(AuditEntry.of(cmd.actor(), AuditActionType.UPDATE_CONFIG, AuditOutcome.DENIED,
            TARGET, key == null ? null : (key.length() > 100 ? key.substring(0, 100) : key), null, attempted,
            "Refusé (" + code + "). Motif fourni : " + reason, cmd.request()));
    }

    private static Map<String, SystemConfigEntry> index(List<SystemConfigEntry> entries) {
        Map<String, SystemConfigEntry> m = new HashMap<>();
        entries.forEach(e -> m.put(e.key(), e));
        return m;
    }

    private static ConfigParameterResponse toResponse(ConfigRules.Definition def, SystemConfigEntry entry) {
        return new ConfigParameterResponse(def.key(), entry == null ? null : entry.value(), def.type().name(),
            def.min(), def.max(), def.unit(), def.description(), entry == null ? null : entry.updatedAt());
    }
}
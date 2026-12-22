package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.UpdateConfigRequest;
import com.kalos.backend.entity.SystemConfigChange;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.exception.AdminConfigException;
import com.kalos.backend.repository.SystemConfigChangeRepository;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.service.SystemConfigEntry;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.util.ConfigRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminConfigServiceImplTest {

    @Mock SystemConfigService systemConfigService;
    @Mock SystemConfigChangeRepository changeRepository;
    @Mock AdminAuditService auditService;

    AdminConfigServiceImpl service;
    final Instant now = Instant.parse("2026-11-22T12:00:00Z");
    final AdminCommandContext cmd = new AdminCommandContext(
            new AdminPrincipal(UUID.randomUUID(), "root@kalos.io", Set.of(AdminRole.SUPER_ADMIN)),
            new AdminRequestContext("10.0.0.1", "JUnit"), "corr-12345678");

    @BeforeEach
    void setUp() {
        service = new AdminConfigServiceImpl(systemConfigService, changeRepository, auditService, Clock.fixed(now, ZoneOffset.UTC));
    }

    private void stubLockedEntries() {
        when(systemConfigService.lockEntries(any())).thenReturn(List.of(
                new SystemConfigEntry(ConfigRules.MIN_AMOUNT, "1000", now),
                new SystemConfigEntry(ConfigRules.MAX_AMOUNT, "200000", now),
                new SystemConfigEntry(ConfigRules.DEPOSIT_TIMEOUT, "30", now)));
    }

    @Test
    void a_key_outside_the_whitelist_is_refused_traced_as_denied_and_never_written() {
        assertThatThrownBy(() -> service.update(cmd, "COINPAYMENTS_PRIVATE_KEY", new UpdateConfigRequest("x", "test")))
                .isInstanceOf(AdminConfigException.class);

        verify(systemConfigService, never()).applyValue(any(), any());
        verify(changeRepository, never()).save(any());
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).recordIndependent(audit.capture());
        assertThat(audit.getValue().outcome()).isEqualTo(AuditOutcome.DENIED);
        assertThat(audit.getValue().newValue().toString()).doesNotContain("attemptedValue");   // aucune valeur arbitraire dans l'audit
    }

    @Test
    void a_value_out_of_bounds_is_refused_and_traced_without_any_write() {
        stubLockedEntries();

        assertThatThrownBy(() -> service.update(cmd, ConfigRules.DEPOSIT_TIMEOUT, new UpdateConfigRequest("4", "trop court")))
                .isInstanceOf(AdminConfigException.class);

        verify(systemConfigService, never()).applyValue(any(), any());
        verify(changeRepository, never()).save(any());
        verify(auditService).recordIndependent(any());
    }

    @Test
    void min_above_the_current_max_is_refused() {
        stubLockedEntries();

        assertThatThrownBy(() -> service.update(cmd, ConfigRules.MIN_AMOUNT, new UpdateConfigRequest("300000", "test")))
                .isInstanceOf(AdminConfigException.class).hasMessageContaining("maximum");
        verify(systemConfigService, never()).applyValue(any(), any());
    }

    @Test
    void a_valid_change_writes_the_history_and_the_audit_in_the_same_transaction() {
        stubLockedEntries();
        when(systemConfigService.applyValue(eq(ConfigRules.DEPOSIT_TIMEOUT), eq("45")))
                .thenReturn(new SystemConfigEntry(ConfigRules.DEPOSIT_TIMEOUT, "45", now));

        var response = service.update(cmd, ConfigRules.DEPOSIT_TIMEOUT, new UpdateConfigRequest("45", "allonger l'attente"));

        assertThat(response.value()).isEqualTo("45");
        ArgumentCaptor<SystemConfigChange> change = ArgumentCaptor.forClass(SystemConfigChange.class);
        verify(changeRepository).save(change.capture());
        assertThat(change.getValue().getOldValue()).isEqualTo("30");
        assertThat(change.getValue().getNewValue()).isEqualTo("45");
        assertThat(change.getValue().getAdminId()).isEqualTo(cmd.actor().id());

        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).record(audit.capture());              // record = MANDATORY : même transaction
        assertThat(audit.getValue().actionType()).isEqualTo(AuditActionType.UPDATE_CONFIG);
        assertThat(audit.getValue().outcome()).isEqualTo(AuditOutcome.SUCCESS);
        verify(auditService, never()).recordIndependent(any());
    }

    @Test
    void the_same_value_in_another_format_is_a_no_op_without_history_or_audit() {
        stubLockedEntries();

        var response = service.update(cmd, ConfigRules.DEPOSIT_TIMEOUT, new UpdateConfigRequest("0030", "rien"));

        assertThat(response.value()).isEqualTo("30");
        verify(systemConfigService, never()).applyValue(any(), any());
        verify(changeRepository, never()).save(any());
        verify(auditService, never()).record(any());
    }
}
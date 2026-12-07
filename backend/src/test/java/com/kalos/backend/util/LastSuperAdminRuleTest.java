package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class LastSuperAdminRuleTest {

    private final UUID a1 = UUID.randomUUID();
    private final UUID a2 = UUID.randomUUID();
    private final UUID other = UUID.randomUUID();

    @Test
    void refuses_to_remove_the_only_active_super_admin() {
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(List.of(a1), a1, false)).isTrue();
    }

    @Test
    void allows_removal_when_another_active_super_admin_remains() {
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(List.of(a1, a2), a1, false)).isFalse();
    }

    @Test
    void allows_operations_that_keep_the_target_super_admin() {
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(List.of(a1), a1, true)).isFalse();
    }

    @Test
    void ignores_targets_that_are_not_active_super_admins() {
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(List.of(a1), other, false)).isFalse();
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(List.of(), other, false)).isFalse();
    }

    @Test
    void second_of_two_successive_resignations_is_refused() {
        List<UUID> active = new ArrayList<>(List.of(a1, a2));
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(active, a1, false)).isFalse();
        active.remove(a1);
        assertThat(LastSuperAdminRule.wouldLeaveNoActiveSuperAdmin(active, a2, false)).isTrue();
    }
}
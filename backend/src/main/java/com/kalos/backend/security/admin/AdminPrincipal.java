package com.kalos.backend.security.admin;

import com.kalos.backend.enums.AdminRole;

import java.util.Set;
import java.util.UUID;

/** Identité de l'administrateur authentifié, extraite du JWT (F2). Ne contient jamais de secret. */
public record AdminPrincipal(UUID id, String email, Set<AdminRole> roles) {

    public boolean hasAnyRole(AdminRole... candidates) {
        for (AdminRole candidate : candidates) {
            if (roles.contains(candidate)) {
                return true;
            }
        }
        return false;
    }
}
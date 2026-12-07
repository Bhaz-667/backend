// AdminUserResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.entity.AdminUser;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AdminStatus;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/** Vue d'un compte. Ne contient jamais de hash de mot de passe, de secret TOTP ni de jeton. */
public record AdminUserResponse(
    UUID id,
    String email,
    String fullName,
    Set<AdminRole> roles,
    AdminStatus status,
    boolean totpEnrolled,
    Instant lastLoginAt,
    Instant lockedUntil,
    Instant createdAt
) {
    public static AdminUserResponse from(AdminUser u) {
        return new AdminUserResponse(u.getId(), u.getEmail(), u.getFullName(), Set.copyOf(u.getRoles()),
            u.getStatus(), u.isTotpEnrolled(), u.getLastLoginAt(), u.getLockedUntil(), u.getCreatedAt());
    }
}
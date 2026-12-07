// AdminProfileResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.AdminRole;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record AdminProfileResponse(
    UUID id,
    String email,
    String fullName,
    Set<AdminRole> roles,
    boolean totpEnrolled,
    Instant lastLoginAt
) {
}
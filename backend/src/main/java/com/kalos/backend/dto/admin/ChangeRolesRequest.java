// ChangeRolesRequest.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.AdminRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record ChangeRolesRequest(
    @NotEmpty Set<AdminRole> roles,
    @NotBlank @Size(max = 500) String reason
) {
}
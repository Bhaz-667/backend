// ConfigChangeResponse.java
package com.kalos.backend.dto.admin;

import java.time.Instant;
import java.util.UUID;

public record ConfigChangeResponse(UUID id, String key, String oldValue, String newValue,
                                   UUID adminId, String reason, Instant changedAt) {
}
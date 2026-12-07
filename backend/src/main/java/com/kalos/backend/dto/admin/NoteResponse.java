// NoteResponse.java
package com.kalos.backend.dto.admin;

import java.time.Instant;
import java.util.UUID;

public record NoteResponse(UUID auditLogId, Instant createdAt, String authorEmail, String note) {
}
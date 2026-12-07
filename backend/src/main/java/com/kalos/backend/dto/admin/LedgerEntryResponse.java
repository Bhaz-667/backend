// LedgerEntryResponse.java
package com.kalos.backend.dto.admin;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record LedgerEntryResponse(UUID id, LedgerEntryType entryType, LedgerAccountCode account,
                                  String currency, BigDecimal amount, String description, Instant createdAt) {
}
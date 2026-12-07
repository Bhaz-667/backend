package com.kalos.backend.repository.stats;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;

import java.math.BigDecimal;

public record DailyLedgerRow(Integer year, Integer month, Integer day, LedgerEntryType type,
                             LedgerAccountCode account, String currency, BigDecimal amount) {
}
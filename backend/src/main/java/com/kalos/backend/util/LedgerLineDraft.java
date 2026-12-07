package com.kalos.backend.util;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;

import java.math.BigDecimal;

/** Ligne de grand livre avant écriture, ou relue pour calcul. currency : "XOF" ou "USDT", jamais mélangées. */
public record LedgerLineDraft(LedgerEntryType type, LedgerAccountCode account, String currency, BigDecimal amount) {
}
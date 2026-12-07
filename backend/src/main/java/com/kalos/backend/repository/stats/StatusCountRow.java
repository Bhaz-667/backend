package com.kalos.backend.repository.stats;

import com.kalos.backend.enums.TransactionStatus;

public record StatusCountRow(TransactionStatus status, long count) {
}
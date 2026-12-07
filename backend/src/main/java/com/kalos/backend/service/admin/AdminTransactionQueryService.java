package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminTransactionDetailResponse;
import com.kalos.backend.dto.admin.AdminTransactionSummaryResponse;
import com.kalos.backend.dto.admin.LedgerResponse;
import com.kalos.backend.dto.admin.NoteResponse;
import com.kalos.backend.dto.admin.StatusHistoryEntryResponse;
import com.kalos.backend.dto.admin.WebhookLogResponse;
import com.kalos.backend.security.admin.AdminCommandContext;

import java.util.List;

public interface AdminTransactionQueryService {

    AdminPage<AdminTransactionSummaryResponse> search(TransactionSearchFilter filter, int page, int size);

    AdminTransactionDetailResponse get(AdminCommandContext cmd, String reference);

    List<StatusHistoryEntryResponse> statusHistory(String reference);

    LedgerResponse ledger(String reference);

    List<WebhookLogResponse> webhooks(AdminCommandContext cmd, String reference);

    List<NoteResponse> notes(String reference);
}
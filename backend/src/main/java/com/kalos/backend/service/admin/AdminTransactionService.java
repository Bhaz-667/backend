package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.AddNoteRequest;
import com.kalos.backend.dto.admin.AdminTransactionActionResponse;
import com.kalos.backend.dto.admin.ForceCompleteRequest;
import com.kalos.backend.dto.admin.ForceRefundRequest;
import com.kalos.backend.dto.admin.MarkRefundExecutedRequest;
import com.kalos.backend.dto.admin.NoteResponse;
import com.kalos.backend.dto.admin.ReconcileRequest;
import com.kalos.backend.security.admin.AdminCommandContext;

/** Commandes métier explicites uniquement : aucune méthode ne permet d'imposer un statut arbitraire. */
public interface AdminTransactionService {

    AdminTransactionActionResponse forceComplete(AdminCommandContext cmd, String reference, ForceCompleteRequest request);

    AdminTransactionActionResponse forceRefund(AdminCommandContext cmd, String reference, ForceRefundRequest request);

    AdminTransactionActionResponse markRefundExecuted(AdminCommandContext cmd, String reference, MarkRefundExecutedRequest request);

    AdminTransactionActionResponse reconcile(AdminCommandContext cmd, String reference, ReconcileRequest request);

    NoteResponse addNote(AdminCommandContext cmd, String reference, AddNoteRequest request);
}
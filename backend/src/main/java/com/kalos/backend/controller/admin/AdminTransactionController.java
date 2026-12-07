package com.kalos.backend.controller.admin;

import com.kalos.backend.dto.admin.AddNoteRequest;
import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminTransactionActionResponse;
import com.kalos.backend.dto.admin.AdminTransactionDetailResponse;
import com.kalos.backend.dto.admin.AdminTransactionSummaryResponse;
import com.kalos.backend.dto.admin.ForceCompleteRequest;
import com.kalos.backend.dto.admin.ForceRefundRequest;
import com.kalos.backend.dto.admin.LedgerResponse;
import com.kalos.backend.dto.admin.MarkRefundExecutedRequest;
import com.kalos.backend.dto.admin.NoteResponse;
import com.kalos.backend.dto.admin.ReconcileRequest;
import com.kalos.backend.dto.admin.StatusHistoryEntryResponse;
import com.kalos.backend.dto.admin.WebhookLogResponse;
import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.security.admin.AdminAuthorities;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.service.admin.AdminTransactionQueryService;
import com.kalos.backend.service.admin.AdminTransactionService;
import com.kalos.backend.service.admin.TransactionSearchFilter;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/transactions")
@Validated
@RequiredArgsConstructor
@Tag(name = "Back-office - Transactions", description = "Lecture : tous les rôles admin. Commandes financières : SUPER_ADMIN et FINANCE_OPERATOR. Notes : SUPER_ADMIN, FINANCE_OPERATOR, COMPLIANCE_OFFICER.")
public class AdminTransactionController {

    private static final String REF = "^[A-Za-z0-9_\\-]{6,64}$"; // H9

    private final AdminTransactionQueryService queryService;
    private final AdminTransactionService commandService;

    // ----------------------------- Lecture -----------------------------

    @GetMapping
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Recherche paginée (tri fixe createdAt DESC, 100 max) ; numéros masqués")
    public AdminPage<AdminTransactionSummaryResponse> search(
        @RequestParam(required = false) @Pattern(regexp = REF) String reference,
        @RequestParam(required = false) TransactionDirection direction,
        @RequestParam(required = false) TransactionStatus status,
        @RequestParam(required = false) CryptoNetworkCode cryptoNetworkCode,
        @RequestParam(required = false) MobileMoneyOperator operator,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
        @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to,
        @RequestParam(required = false) @Pattern(regexp = "^\\+?[0-9]{8,15}$", message = "Numéro au format E.164, sans espace") String phone,
        @RequestParam(required = false) @Size(max = 100) String txHash,
        @RequestParam(required = false) @Size(max = 100) String providerReference,
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return queryService.search(new TransactionSearchFilter(reference, direction, status, cryptoNetworkCode, operator,
            from, to, phone, txHash, providerReference), page, size);
    }

    @GetMapping("/{reference}")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Détail : numéros et adresse de réception complets pour SUPER_ADMIN/FINANCE_OPERATOR (accès tracé), masqués sinon")
    public AdminTransactionDetailResponse get(@AuthenticationPrincipal AdminPrincipal actor,
                                              @PathVariable @Pattern(regexp = REF) String reference, HttpServletRequest http) {
        return queryService.get(AdminCommandContext.from(actor, http), reference);
    }

    @GetMapping("/{reference}/status-history")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Transitions et résolutions décidées depuis le back-office (hors transitions automatiques)")
    public List<StatusHistoryEntryResponse> statusHistory(@PathVariable @Pattern(regexp = REF) String reference) {
        return queryService.statusHistory(reference);
    }

    @GetMapping("/{reference}/ledger")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Écritures du grand livre et créance REFUND_PAYABLE encore ouverte")
    public LedgerResponse ledger(@PathVariable @Pattern(regexp = REF) String reference) {
        return queryService.ledger(reference);
    }

    @GetMapping("/{reference}/webhooks")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Journaux de webhooks ; payload brut pour SUPER_ADMIN/FINANCE_OPERATOR uniquement, en-têtes jamais exposés")
    public List<WebhookLogResponse> webhooks(@AuthenticationPrincipal AdminPrincipal actor,
                                             @PathVariable @Pattern(regexp = REF) String reference, HttpServletRequest http) {
        return queryService.webhooks(AdminCommandContext.from(actor, http), reference);
    }

    @GetMapping("/{reference}/notes")
    @PreAuthorize(AdminAuthorities.ANY_ADMIN)
    @Operation(summary = "Notes internes (jamais exposées sur l'API publique)")
    public List<NoteResponse> notes(@PathVariable @Pattern(regexp = REF) String reference) {
        return queryService.notes(reference);
    }

    // ---------------------------- Commandes ----------------------------

    @PostMapping("/{reference}/force-complete")
    @PreAuthorize(AdminAuthorities.FINANCE)
    @Operation(summary = "Résolution positive : COMPLETED + écritures du flux normal. Rejouable (replayed=true).")
    public AdminTransactionActionResponse forceComplete(@AuthenticationPrincipal AdminPrincipal actor,
                                                        @PathVariable @Pattern(regexp = REF) String reference,
                                                        @Valid @RequestBody ForceCompleteRequest request, HttpServletRequest http) {
        return commandService.forceComplete(AdminCommandContext.from(actor, http), reference, request);
    }

    @PostMapping("/{reference}/force-refund")
    @PreAuthorize(AdminAuthorities.FINANCE)
    @Operation(summary = "Résolution négative : REFUNDED (refundExecuted=false) + créance REFUND_PAYABLE. Libère le marqueur d'ambiguïté.")
    public AdminTransactionActionResponse forceRefund(@AuthenticationPrincipal AdminPrincipal actor,
                                                      @PathVariable @Pattern(regexp = REF) String reference,
                                                      @Valid @RequestBody ForceRefundRequest request, HttpServletRequest http) {
        return commandService.forceRefund(AdminCommandContext.from(actor, http), reference, request);
    }

    @PostMapping("/{reference}/mark-refund-executed")
    @PreAuthorize(AdminAuthorities.FINANCE)
    @Operation(summary = "Enregistre la preuve du remboursement et solde REFUND_PAYABLE (refundExecuted=true)")
    public AdminTransactionActionResponse markRefundExecuted(@AuthenticationPrincipal AdminPrincipal actor,
                                                             @PathVariable @Pattern(regexp = REF) String reference,
                                                             @Valid @RequestBody MarkRefundExecutedRequest request, HttpServletRequest http) {
        return commandService.markRefundExecuted(AdminCommandContext.from(actor, http), reference, request);
    }

    @PostMapping("/{reference}/reconcile")
    @PreAuthorize(AdminAuthorities.FINANCE)
    @Operation(summary = "Relecture du statut chez le fournisseur. Refusée (409) si un envoi ambigu n'est pas résolu ; n'initie jamais d'envoi.")
    public AdminTransactionActionResponse reconcile(@AuthenticationPrincipal AdminPrincipal actor,
                                                    @PathVariable @Pattern(regexp = REF) String reference,
                                                    @Valid @RequestBody ReconcileRequest request, HttpServletRequest http) {
        return commandService.reconcile(AdminCommandContext.from(actor, http), reference, request);
    }

    @PostMapping("/{reference}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(AdminAuthorities.NOTE_WRITERS)
    @Operation(summary = "Ajoute une note interne horodatée et auditée, sans effet financier")
    public NoteResponse addNote(@AuthenticationPrincipal AdminPrincipal actor,
                                @PathVariable @Pattern(regexp = REF) String reference,
                                @Valid @RequestBody AddNoteRequest request, HttpServletRequest http) {
        return commandService.addNote(AdminCommandContext.from(actor, http), reference, request);
    }
}
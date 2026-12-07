package com.kalos.backend.service.admin;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.dto.admin.AdminPage;
import com.kalos.backend.dto.admin.AdminTransactionDetailResponse;
import com.kalos.backend.dto.admin.AdminTransactionSummaryResponse;
import com.kalos.backend.dto.admin.LedgerEntryResponse;
import com.kalos.backend.dto.admin.LedgerResponse;
import com.kalos.backend.dto.admin.NoteResponse;
import com.kalos.backend.dto.admin.StatusHistoryEntryResponse;
import com.kalos.backend.dto.admin.WebhookLogResponse;
import com.kalos.backend.entity.AdminAuditLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.exception.AdminTransactionException;
import com.kalos.backend.repository.PaymentWebhookLogRepository;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.service.AuditSearchCriteria;
import com.kalos.backend.util.AdminResolutionRules;
import com.kalos.backend.util.LedgerLineDraft;
import com.kalos.backend.util.RefundLedgerMath;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class AdminTransactionQueryServiceImpl implements AdminTransactionQueryService {

    private static final String TARGET = "TRANSACTION";
    private static final int MAX_PAGE_SIZE = 100;
    private static final int MAX_AUDIT_ROWS = 200;
    private static final Set<AuditActionType> STATUS_ACTIONS =
        EnumSet.of(AuditActionType.RESOLVE_MANUAL_REVIEW, AuditActionType.REFUND_MARK_PAID, AuditActionType.RETRY_RECONCILIATION);

    private final TransactionRepository transactionRepository;
    private final TransactionLedgerRepository ledgerRepository;
    private final PaymentWebhookLogRepository webhookLogRepository;
    private final AdminTransactionMapper mapper;
    private final AdminAuditService auditService;
    private final ObjectMapper objectMapper;

    @Override
    public AdminPage<AdminTransactionSummaryResponse> search(TransactionSearchFilter f, int page, int size) {
        if (f.from() != null && f.to() != null && f.from().isAfter(f.to())) {
            throw AdminTransactionException.invalidFilter("La date de début doit précéder la date de fin.");
        }
        Specification<Transaction> spec = (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.reference() != null) p.add(cb.equal(root.get("reference"), f.reference()));
            if (f.direction() != null) p.add(cb.equal(root.get("direction"), f.direction()));
            if (f.status() != null) p.add(cb.equal(root.get("status"), f.status()));
            if (f.cryptoNetworkCode() != null) p.add(cb.equal(root.get("cryptoNetworkCode"), f.cryptoNetworkCode())); // H2
            if (f.operator() != null) p.add(cb.equal(root.get("mobileMoneyOperator"), f.operator()));                 // H2
            if (f.from() != null) p.add(cb.greaterThanOrEqualTo(root.get("createdAt"), f.from()));
            if (f.to() != null) p.add(cb.lessThan(root.get("createdAt"), f.to()));
            if (f.phone() != null) {
                p.add(cb.or(cb.equal(root.get("destinationPhoneNumber"), f.phone()),
                    cb.equal(root.get("payerPhoneNumber"), f.phone())));
            }
            if (f.txHash() != null) p.add(cb.equal(root.get("onChainTxHash"), f.txHash()));
            if (f.providerReference() != null) p.add(cb.equal(root.get("payoutProviderReference"), f.providerReference()));
            return cb.and(p.toArray(new Predicate[0]));
        };
        PageRequest pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE),
            Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
        Page<Transaction> result = transactionRepository.findAll(spec, pageable);
        return AdminPage.from(result, mapper::toSummary);
    }

    @Override
    public AdminTransactionDetailResponse get(AdminCommandContext cmd, String reference) {
        Transaction tx = find(reference);
        boolean fullContact = canSeeSensitive(cmd);
        if (fullContact) {
            auditService.recordIndependent(AuditEntry.of(cmd.actor(), AuditActionType.VIEW_SENSITIVE_DATA, AuditOutcome.SUCCESS,
                TARGET, reference, null, Map.of("fields", List.of("phone", "receptionAddress"), "correlationId", cmd.correlationId()),
                null, cmd.request()));
        }
        return mapper.toDetail(tx, fullContact, availableActions(tx, cmd));
    }

    @Override
    public List<StatusHistoryEntryResponse> statusHistory(String reference) {
        find(reference);
        return auditEntries(reference, null).stream()
            .filter(a -> STATUS_ACTIONS.contains(a.getActionType()))
            .map(a -> {
                JsonNode before = parse(a.getOldValueJson());
                JsonNode after = parse(a.getNewValueJson());
                return new StatusHistoryEntryResponse(a.getCreatedAt(), a.getActionType(), a.getAdminEmail(),
                    text(before, "status"), text(after, "status"), a.getReason(), text(after, "correlationId"));
            })
            .filter(e -> e.toStatus() != null)
            .toList();
    }

    @Override
    public LedgerResponse ledger(String reference) {
        Transaction tx = find(reference);
        var rows = ledgerRepository.findByTransactionIdOrderByCreatedAtAsc(tx.getId());
        List<LedgerEntryResponse> entries = rows.stream()
            .map(l -> new LedgerEntryResponse(l.getId(), l.getEntryType(), l.getAccountCode(), l.getCurrency(),
                l.getAmount(), l.getDescription(), l.getCreatedAt()))                                         // H4
            .toList();
        var debt = RefundLedgerMath.openRefundPayable(rows.stream()
            .map(l -> new LedgerLineDraft(l.getEntryType(), l.getAccountCode(), l.getCurrency(), l.getAmount())).toList());
        return new LedgerResponse(entries, debt.map(RefundLedgerMath.OpenDebt::currency).orElse(null),
            debt.map(RefundLedgerMath.OpenDebt::amount).orElse(null));
    }

    @Override
    public List<WebhookLogResponse> webhooks(AdminCommandContext cmd, String reference) {
        Transaction tx = find(reference);
        boolean raw = canSeeSensitive(cmd);
        List<WebhookLogResponse> logs = webhookLogRepository.findByTransactionIdOrderByCreatedAtAsc(tx.getId()).stream()
            .map(w -> new WebhookLogResponse(w.getId(), String.valueOf(w.getSource()), String.valueOf(w.getStatus()),
                w.getCreatedAt(), raw ? w.getRawPayload() : null))                                            // H5 ; en-têtes jamais exposés
            .toList();
        if (raw && !logs.isEmpty()) {
            auditService.recordIndependent(AuditEntry.of(cmd.actor(), AuditActionType.VIEW_SENSITIVE_DATA, AuditOutcome.SUCCESS,
                TARGET, reference, null, Map.of("fields", List.of("webhookRawPayload"), "correlationId", cmd.correlationId()),
                null, cmd.request()));
        }
        return logs;
    }

    @Override
    public List<NoteResponse> notes(String reference) {
        find(reference);
        return auditEntries(reference, AuditActionType.TRANSACTION_NOTE).stream()
            .map(a -> new NoteResponse(a.getId(), a.getCreatedAt(), a.getAdminEmail(), text(parse(a.getNewValueJson()), "note")))
            .toList();
    }

    // ---------------------------------------------------------------------

    private Transaction find(String reference) {
        return transactionRepository.findByReference(reference).orElseThrow(AdminTransactionException::notFound);
    }

    private boolean canSeeSensitive(AdminCommandContext cmd) {
        return cmd.actor().hasAnyRole(AdminRole.SUPER_ADMIN, AdminRole.FINANCE_OPERATOR);
    }

    private Set<String> availableActions(Transaction tx, AdminCommandContext cmd) {
        Set<String> actions = new LinkedHashSet<>();
        boolean flux2 = mapper.isFlux2(tx);
        if (canSeeSensitive(cmd)) {
            if (AdminResolutionRules.canForceComplete(flux2, tx.getStatus())) actions.add("FORCE_COMPLETE");
            if (AdminResolutionRules.canForceRefund(flux2, tx.getStatus()) && tx.getPayoutProviderReference() == null) actions.add("FORCE_REFUND");
            if (AdminResolutionRules.canMarkRefundExecuted(tx.getStatus(), tx.getRefundExecutedAt() != null)) actions.add("MARK_REFUND_EXECUTED");
            if (AdminResolutionRules.canReconcile(flux2, tx.getStatus())
                && AdminResolutionRules.reconciliationIsQueryOnly(tx.getPayoutProviderReference() != null)) actions.add("RECONCILE");
        }
        if (cmd.actor().hasAnyRole(AdminRole.SUPER_ADMIN, AdminRole.FINANCE_OPERATOR, AdminRole.COMPLIANCE_OFFICER)) {
            actions.add("ADD_NOTE");
        }
        return actions;
    }

    private List<AdminAuditLog> auditEntries(String reference, AuditActionType type) {
        return auditService.search(new AuditSearchCriteria(null, type, AuditOutcome.SUCCESS, TARGET, reference, null, null),
            PageRequest.of(0, MAX_AUDIT_ROWS, Sort.by(Sort.Direction.ASC, "createdAt"))).getContent();
    }

    private JsonNode parse(String json) {
        try {
            return json == null ? null : objectMapper.readTree(json);
        } catch (Exception e) {
            return null;
        }
    }

    private static String text(JsonNode node, String field) {
        return node != null && node.hasNonNull(field) ? node.get(field).asText() : null;
    }
}
package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.AddNoteRequest;
import com.kalos.backend.dto.admin.AdminTransactionActionResponse;
import com.kalos.backend.dto.admin.ForceCompleteRequest;
import com.kalos.backend.dto.admin.ForceRefundRequest;
import com.kalos.backend.dto.admin.MarkRefundExecutedRequest;
import com.kalos.backend.dto.admin.NoteResponse;
import com.kalos.backend.dto.admin.ReconcileRequest;
import com.kalos.backend.entity.AdminAuditLog;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.enums.RefundProofType;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.AdminTransactionException;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.util.AdminResolutionRules;
import com.kalos.backend.util.LedgerLineDraft;
import com.kalos.backend.util.ProofValidator;
import com.kalos.backend.util.RefundLedgerMath;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Chaque commande financière : verrou pessimiste (findByReferenceForUpdate), éligibilité, preuves, écriture via les
 * supports existants, contrôle de post-condition, trace d'audit dans la MÊME transaction. Les refus sont tracés en
 * DENIED dans une transaction indépendante. Les valeurs d'audit sont une liste blanche : aucun numéro de téléphone.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminTransactionServiceImpl implements AdminTransactionService {

    private static final String TARGET = "TRANSACTION";

    private final TransactionRepository transactionRepository;
    private final TransactionLedgerRepository ledgerRepository;
    private final AdminSettlementBridge bridge;
    private final AdminTransactionMapper mapper;
    private final AdminAuditService auditService;
    private final Clock clock;

    // =====================================================================
    // FORCE_COMPLETE
    // =====================================================================

    @Override
    @Transactional
    public AdminTransactionActionResponse forceComplete(AdminCommandContext cmd, String reference, ForceCompleteRequest req) {
        Transaction tx = lock(reference);
        boolean flux2 = mapper.isFlux2(tx);
        TransactionStatus before = tx.getStatus();
        String ref = trimToNull(req.payoutProviderReference());
        String hash = trimToNull(req.onChainTxHash());

        if (before == TransactionStatus.COMPLETED) {
            if (Objects.equals(tx.getPayoutProviderReference(), ref) && (!flux2 || Objects.equals(tx.getOnChainTxHash(), hash))) {
                return response(tx, before, true, null, cmd);        // rejeu : aucune écriture, aucune trace
            }
            throw AdminTransactionException.evidenceConflict();
        }
        if (!AdminResolutionRules.canForceComplete(flux2, before) || !before.canTransitionTo(TransactionStatus.COMPLETED)) {
            throw denied(cmd, tx, AuditActionType.RESOLVE_MANUAL_REVIEW, "FORCE_COMPLETE", "statut incompatible");
        }
        validateCompletionEvidence(tx, flux2, ref, hash);

        Map<String, Object> beforeValues = snapshot(tx);
        if (flux2) {
            bridge.completeFlux2(tx, hash, ref);
        } else {
            if (hash != null && tx.getOnChainTxHash() == null) {
                tx.setOnChainTxHash(hash);
            }
            bridge.completeFlux1(tx, ref);
        }
        requireStatus(tx, TransactionStatus.COMPLETED);

        AdminAuditLog audit = auditService.record(AuditEntry.of(cmd.actor(), AuditActionType.RESOLVE_MANUAL_REVIEW,
            AuditOutcome.SUCCESS, TARGET, reference, beforeValues, outcome("FORCE_COMPLETE", tx, cmd, Map.of()),
            req.reason(), cmd.request()));
        return response(tx, before, false, audit.getId(), cmd);
    }

    private void validateCompletionEvidence(Transaction tx, boolean flux2, String ref, String hash) {
        if (!ProofValidator.isValidProviderReference(ref)) {
            throw AdminTransactionException.invalidEvidence(
                "payoutProviderReference invalide (4 à 100 caractères : lettres, chiffres, _ . : -).");
        }
        if (tx.getPayoutProviderReference() != null && !tx.getPayoutProviderReference().equals(ref)) {
            throw AdminTransactionException.evidenceConflict();
        }
        if (flux2) {
            String network = tx.getCryptoNetworkCode().name();
            if (!ProofValidator.isValidTxHash(network, hash)) {
                throw AdminTransactionException.invalidEvidence("onChainTxHash invalide pour le réseau " + network + ".");
            }
            if (tx.getOnChainTxHash() != null && !tx.getOnChainTxHash().equals(hash)) {
                throw AdminTransactionException.evidenceConflict();
            }
            if (transactionRepository.existsByOnChainTxHashAndIdNot(hash, tx.getId())) {
                throw AdminTransactionException.evidenceAlreadyUsed();
            }
        } else if (hash != null && tx.getOnChainTxHash() == null
            && !ProofValidator.isValidTxHash(tx.getCryptoNetworkCode().name(), hash)) {
            throw AdminTransactionException.invalidEvidence("onChainTxHash invalide.");
        }
        if (transactionRepository.existsByPayoutProviderReferenceAndIdNot(ref, tx.getId())) {
            throw AdminTransactionException.evidenceAlreadyUsed();
        }
    }

    // =====================================================================
    // FORCE_REFUND : REFUNDED, refund_executed_at = NULL, créance REFUND_PAYABLE ouverte
    // =====================================================================

    @Override
    @Transactional
    public AdminTransactionActionResponse forceRefund(AdminCommandContext cmd, String reference, ForceRefundRequest req) {
        Transaction tx = lock(reference);
        boolean flux2 = mapper.isFlux2(tx);
        TransactionStatus before = tx.getStatus();

        if (before == TransactionStatus.REFUNDED) {
            return response(tx, before, true, null, cmd);            // rejeu : la créance existe déjà, aucune écriture
        }
        if (!AdminResolutionRules.canForceRefund(flux2, before) || !before.canTransitionTo(TransactionStatus.REFUNDED)) {
            throw denied(cmd, tx, AuditActionType.RESOLVE_MANUAL_REVIEW, "FORCE_REFUND", "statut incompatible");
        }
        if (tx.getPayoutProviderReference() != null) {
            // Une référence fournisseur existe : un versement a pu partir. Réconciliation d'abord.
            throw denied(cmd, tx, AuditActionType.RESOLVE_MANUAL_REVIEW, "FORCE_REFUND", "référence fournisseur existante",
                AdminTransactionException.payoutReferenceExists());
        }

        Map<String, Object> beforeValues = snapshot(tx);
        tx.setCryptoPayoutAttemptedAt(null);                         // libère le marqueur d'ambiguïté
        if (flux2) {
            bridge.refundFlux2(tx, req.reason());
        } else {
            bridge.refundFlux1(tx, req.reason());
        }
        tx.setRefundExecutedAt(null);                                // le remboursement reste à exécuter
        requireStatus(tx, TransactionStatus.REFUNDED);
        if (openDebt(tx).isEmpty()) {
            throw new IllegalStateException("FORCE_REFUND n'a pas constaté de créance REFUND_PAYABLE : annulation");
        }

        AdminAuditLog audit = auditService.record(AuditEntry.of(cmd.actor(), AuditActionType.RESOLVE_MANUAL_REVIEW,
            AuditOutcome.SUCCESS, TARGET, reference, beforeValues,
            outcome("FORCE_REFUND", tx, cmd, Map.of("markerCleared", beforeValues.get("payoutAttemptMarkerSet"))),
            req.reason(), cmd.request()));
        return response(tx, before, false, audit.getId(), cmd);
    }

    // =====================================================================
    // MARK_REFUND_EXECUTED : preuve, refund_executed_at, solde de REFUND_PAYABLE
    // =====================================================================

    @Override
    @Transactional
    public AdminTransactionActionResponse markRefundExecuted(AdminCommandContext cmd, String reference, MarkRefundExecutedRequest req) {
        Transaction tx = lock(reference);
        boolean flux2 = mapper.isFlux2(tx);
        TransactionStatus before = tx.getStatus();
        String proof = req.proofReference().trim();

        if (tx.getRefundExecutedAt() != null) {
            if (proof.equals(tx.getRefundProofReference())) {
                return response(tx, before, true, null, cmd);        // rejeu : la créance est déjà soldée
            }
            throw AdminTransactionException.evidenceConflict();
        }
        if (!AdminResolutionRules.canMarkRefundExecuted(before, false)) {
            throw denied(cmd, tx, AuditActionType.REFUND_MARK_PAID, "MARK_REFUND_EXECUTED", "aucun remboursement dû");
        }
        validateRefundProof(tx, flux2, req, proof);

        List<LedgerLineDraft> drafts = RefundLedgerMath.settlementDrafts(flux2,
            openDebt(tx).orElseThrow(AdminTransactionException::noOpenRefundPayable));

        Map<String, Object> beforeValues = snapshot(tx);
        bridge.postRefundSettlement(tx, drafts, "Remboursement exécuté, preuve " + proof);
        tx.setRefundExecutedAt(Instant.now(clock));
        tx.setRefundProofReference(proof);
        tx.setRefundExecutedBy(cmd.actor().id());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("proofType", req.proofType());
        extra.put("operator", req.operator());
        extra.put("network", req.network());
        extra.put("settledCurrency", drafts.get(0).currency());
        extra.put("settledAmount", drafts.get(0).amount());
        AdminAuditLog audit = auditService.record(AuditEntry.of(cmd.actor(), AuditActionType.REFUND_MARK_PAID,
            AuditOutcome.SUCCESS, TARGET, reference, beforeValues, outcome("MARK_REFUND_EXECUTED", tx, cmd, extra),
            req.reason(), cmd.request()));
        return response(tx, before, false, audit.getId(), cmd);
    }

    private void validateRefundProof(Transaction tx, boolean flux2, MarkRefundExecutedRequest req, String proof) {
        RefundProofType expected = flux2 ? RefundProofType.MOBILE_MONEY_TRANSFER : RefundProofType.ON_CHAIN_TRANSFER;
        if (req.proofType() != expected) {
            throw AdminTransactionException.invalidEvidence("Ce flux exige une preuve de type " + expected + ".");
        }
        if (flux2) {
            if (!ProofValidator.isValidProviderReference(proof)) {
                throw AdminTransactionException.invalidEvidence("Référence de transfert Mobile Money invalide.");
            }
        } else {
            String network = tx.getCryptoNetworkCode().name();
            if (req.network() != null && !req.network().name().equals(network)) {
                throw AdminTransactionException.invalidEvidence("Le réseau fourni ne correspond pas à la transaction.");
            }
            if (!ProofValidator.isValidTxHash(network, proof)) {
                throw AdminTransactionException.invalidEvidence("Hash on-chain invalide pour le réseau " + network + ".");
            }
        }
        if (transactionRepository.existsByRefundProofReferenceAndIdNot(proof, tx.getId())) {
            throw AdminTransactionException.evidenceAlreadyUsed();
        }
    }

    // =====================================================================
    // RECONCILE : relecture du statut chez le fournisseur, jamais d'envoi
    // =====================================================================

    /** Pas de @Transactional : la réconciliation prend ses propres verrous et fait des appels HTTP ; aucune transaction n'est tenue pendant l'appel. */
    @Override
    public AdminTransactionActionResponse reconcile(AdminCommandContext cmd, String reference, ReconcileRequest req) {
        Transaction tx = transactionRepository.findByReference(reference).orElseThrow(AdminTransactionException::notFound);
        TransactionStatus before = tx.getStatus();

        if (!AdminResolutionRules.canReconcile(mapper.isFlux2(tx), before)) {
            throw denied(cmd, tx, AuditActionType.RETRY_RECONCILIATION, "RECONCILE", "statut incompatible");
        }
        if (!AdminResolutionRules.reconciliationIsQueryOnly(tx.getPayoutProviderReference() != null)) {
            throw denied(cmd, tx, AuditActionType.RETRY_RECONCILIATION, "RECONCILE", "envoi ambigu non résolu",
                AdminTransactionException.reconciliationBlocked());
        }

        Map<String, Object> beforeValues = snapshot(tx);
        try {
            bridge.reconcile(tx);
        } catch (RuntimeException e) {
            auditService.recordIndependent(AuditEntry.of(cmd.actor(), AuditActionType.RETRY_RECONCILIATION,
                AuditOutcome.FAILURE, TARGET, reference, beforeValues, Map.of("correlationId", cmd.correlationId()),
                "Échec technique : " + e.getClass().getSimpleName(), cmd.request()));
            throw e;
        }
        Transaction after = transactionRepository.findByReference(reference).orElseThrow(AdminTransactionException::notFound);
        AdminAuditLog audit = auditService.recordIndependent(AuditEntry.of(cmd.actor(), AuditActionType.RETRY_RECONCILIATION,
            AuditOutcome.SUCCESS, TARGET, reference, beforeValues, outcome("RECONCILE", after, cmd, Map.of()),
            req.reason(), cmd.request()));
        return response(after, before, false, audit.getId(), cmd);
    }

    // =====================================================================
    // Note interne : jamais d'effet financier, portée par l'audit immuable
    // =====================================================================

    @Override
    @Transactional
    public NoteResponse addNote(AdminCommandContext cmd, String reference, AddNoteRequest req) {
        transactionRepository.findByReference(reference).orElseThrow(AdminTransactionException::notFound);
        String note = req.note().trim();
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("note", note);
        values.put("correlationId", cmd.correlationId());
        AdminAuditLog saved = auditService.record(AuditEntry.of(cmd.actor(), AuditActionType.TRANSACTION_NOTE,
            AuditOutcome.SUCCESS, TARGET, reference, null, values, null, cmd.request()));
        return new NoteResponse(saved.getId(), saved.getCreatedAt(), cmd.actor().email(), note);
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    private Transaction lock(String reference) {
        return transactionRepository.findByReferenceForUpdate(reference).orElseThrow(AdminTransactionException::notFound);
    }

    private java.util.Optional<RefundLedgerMath.OpenDebt> openDebt(Transaction tx) {
        List<LedgerLineDraft> lines = ledgerRepository.findByTransactionIdOrderByCreatedAtAsc(tx.getId()).stream()
            .map(l -> new LedgerLineDraft(l.getEntryType(), l.getAccountCode(), l.getCurrency(), l.getAmount())) // H4
            .toList();
        return RefundLedgerMath.openRefundPayable(lines);
    }

    private void requireStatus(Transaction tx, TransactionStatus expected) {
        if (tx.getStatus() != expected) {
            throw new IllegalStateException("Post-condition violée : statut " + tx.getStatus() + " au lieu de " + expected);
        }
    }

    private AdminTransactionException denied(AdminCommandContext cmd, Transaction tx, AuditActionType type, String action, String why) {
        return denied(cmd, tx, type, action, why, AdminTransactionException.invalidState(action, tx.getStatus()));
    }

    private AdminTransactionException denied(AdminCommandContext cmd, Transaction tx, AuditActionType type, String action,
                                             String why, AdminTransactionException toThrow) {
        auditService.recordIndependent(AuditEntry.of(cmd.actor(), type, AuditOutcome.DENIED, TARGET, tx.getReference(),
            snapshot(tx), Map.of("attempted", action, "correlationId", cmd.correlationId()),
            action + " refusé : " + why, cmd.request()));
        return toThrow;
    }

    private Map<String, Object> snapshot(Transaction tx) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("status", tx.getStatus());
        m.put("onChainTxHash", tx.getOnChainTxHash());
        m.put("payoutProviderReference", tx.getPayoutProviderReference());
        m.put("payoutAttemptMarkerSet", tx.getCryptoPayoutAttemptedAt() != null);
        m.put("refundExecutedAt", tx.getRefundExecutedAt());
        m.put("refundProofReference", tx.getRefundProofReference());
        return m;
    }

    private Map<String, Object> outcome(String decision, Transaction tx, AdminCommandContext cmd, Map<String, Object> extra) {
        Map<String, Object> m = snapshot(tx);
        m.put("decision", decision);
        m.put("correlationId", cmd.correlationId());
        m.putAll(extra);
        return m;
    }

    private AdminTransactionActionResponse response(Transaction tx, TransactionStatus before, boolean replayed,
                                                    UUID auditId, AdminCommandContext cmd) {
        boolean executed = tx.getRefundExecutedAt() != null;
        return new AdminTransactionActionResponse(tx.getReference(), before, tx.getStatus(), replayed,
            AdminResolutionRules.refundState(tx.getStatus(), executed), executed, tx.getRefundExecutedAt(),
            auditId, cmd.correlationId());
    }

    private static String trimToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
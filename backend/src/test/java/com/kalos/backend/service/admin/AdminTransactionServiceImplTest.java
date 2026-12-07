package com.kalos.backend.service.admin;

import com.kalos.backend.dto.admin.ForceRefundRequest;
import com.kalos.backend.dto.admin.MarkRefundExecutedRequest;
import com.kalos.backend.dto.admin.ReconcileRequest;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.AdminRole;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.enums.RefundProofType;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.AdminTransactionException;
import com.kalos.backend.repository.TransactionLedgerRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.security.admin.AdminCommandContext;
import com.kalos.backend.security.admin.AdminPrincipal;
import com.kalos.backend.security.admin.AdminRequestContext;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminTransactionServiceImplTest {

    @Mock TransactionRepository transactionRepository;
    @Mock TransactionLedgerRepository ledgerRepository;
    @Mock AdminSettlementBridge bridge;
    @Mock AdminTransactionMapper mapper;
    @Mock AdminAuditService auditService;

    AdminTransactionServiceImpl service;
    final AdminCommandContext cmd = new AdminCommandContext(
        new AdminPrincipal(UUID.randomUUID(), "fin@kalos.io", Set.of(AdminRole.FINANCE_OPERATOR)),
        new AdminRequestContext("10.0.0.1", "JUnit"), "corr-12345678");

    @BeforeEach
    void setUp() {
        service = new AdminTransactionServiceImpl(transactionRepository, ledgerRepository, bridge, mapper, auditService,
            Clock.fixed(Instant.parse("2026-11-21T12:00:00Z"), ZoneOffset.UTC));
    }

    private Transaction tx(TransactionDirection direction, TransactionStatus status) {
        Transaction t = new Transaction();
        t.setId(UUID.randomUUID());
        t.setReference("KAL-REF-0001");
        t.setDirection(direction);
        t.setStatus(status);
        when(transactionRepository.findByReferenceForUpdate("KAL-REF-0001")).thenReturn(Optional.of(t));
        when(mapper.isFlux2(t)).thenReturn(direction == TransactionDirection.MOBILE_MONEY_TO_CRYPTO);
        return t;
    }

    @Test
    void force_refund_is_refused_when_a_provider_reference_exists_and_traces_a_denial() {
        Transaction t = tx(TransactionDirection.MOBILE_MONEY_TO_CRYPTO, TransactionStatus.CRYPTO_PAYOUT_PROCESSING);
        t.setPayoutProviderReference("CP-WITHDRAWAL-1");

        assertThatThrownBy(() -> service.forceRefund(cmd, "KAL-REF-0001", new ForceRefundRequest("vérifié", true)))
            .isInstanceOf(AdminTransactionException.class).hasMessageContaining("réconciliation");

        verifyNoInteractions(bridge);
        ArgumentCaptor<AuditEntry> audit = ArgumentCaptor.forClass(AuditEntry.class);
        verify(auditService).recordIndependent(audit.capture());
        assertThat(audit.getValue().outcome()).isEqualTo(AuditOutcome.DENIED);
    }

    @Test
    void force_refund_on_an_already_refunded_transaction_is_a_replay_without_any_ledger_write() {
        tx(TransactionDirection.CRYPTO_TO_MOBILE_MONEY, TransactionStatus.REFUNDED);

        var response = service.forceRefund(cmd, "KAL-REF-0001", new ForceRefundRequest("double clic", true));

        assertThat(response.replayed()).isTrue();
        verifyNoInteractions(bridge);
        verify(auditService, never()).record(any());
    }

    @Test
    void mark_refund_executed_twice_with_the_same_proof_is_a_replay_and_never_settles_twice() {
        Transaction t = tx(TransactionDirection.MOBILE_MONEY_TO_CRYPTO, TransactionStatus.REFUNDED);
        t.setRefundExecutedAt(Instant.parse("2026-11-20T10:00:00Z"));
        t.setRefundProofReference("TM-PROOF-0001");

        var response = service.markRefundExecuted(cmd, "KAL-REF-0001", new MarkRefundExecutedRequest(
            "rejeu", RefundProofType.MOBILE_MONEY_TRANSFER, "TM-PROOF-0001", null, null));

        assertThat(response.replayed()).isTrue();
        verify(bridge, never()).postRefundSettlement(any(), any(), any());
    }

    @Test
    void mark_refund_executed_with_a_different_proof_is_a_conflict() {
        Transaction t = tx(TransactionDirection.MOBILE_MONEY_TO_CRYPTO, TransactionStatus.REFUNDED);
        t.setRefundExecutedAt(Instant.parse("2026-11-20T10:00:00Z"));
        t.setRefundProofReference("TM-PROOF-0001");

        assertThatThrownBy(() -> service.markRefundExecuted(cmd, "KAL-REF-0001", new MarkRefundExecutedRequest(
            "autre preuve", RefundProofType.MOBILE_MONEY_TRANSFER, "TM-PROOF-0002", null, null)))
            .isInstanceOf(AdminTransactionException.class);
        verify(bridge, never()).postRefundSettlement(any(), any(), any());
    }

    @Test
    void reconcile_is_blocked_on_an_unresolved_ambiguous_send_and_never_reaches_the_provider() {
        Transaction t = new Transaction();
        t.setReference("KAL-REF-0001");
        t.setDirection(TransactionDirection.MOBILE_MONEY_TO_CRYPTO);
        t.setStatus(TransactionStatus.CRYPTO_PAYOUT_PROCESSING);
        t.setCryptoPayoutAttemptedAt(Instant.parse("2026-11-21T11:00:00Z"));   // marqueur posé, aucune référence
        when(transactionRepository.findByReference("KAL-REF-0001")).thenReturn(Optional.of(t));
        when(mapper.isFlux2(t)).thenReturn(true);

        assertThatThrownBy(() -> service.reconcile(cmd, "KAL-REF-0001", new ReconcileRequest("relance")))
            .isInstanceOf(AdminTransactionException.class).hasMessageContaining("Envoi ambigu");

        verify(bridge, never()).reconcile(any());
    }
}
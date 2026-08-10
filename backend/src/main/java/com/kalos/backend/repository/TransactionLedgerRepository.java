package com.kalos.backend.repository;

import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.enums.LedgerAccountCode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface TransactionLedgerRepository extends JpaRepository<TransactionLedger, UUID> {

    List<TransactionLedger> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    List<TransactionLedger> findByTransactionIdAndAccountCode(UUID transactionId, LedgerAccountCode accountCode);

    /**
     * Solde net (crédits - débits) d'un compte donné sur une période : brique de base
     * pour les rapports de réconciliation comptable et les contrôles d'audit.
     */
    @Query("""
        select coalesce(sum(case when l.entryType = com.kalos.backend.enums.LedgerEntryType.CREDIT then l.amount
                                  else -l.amount end), 0)
        from TransactionLedger l
        where l.accountCode = :accountCode
          and l.createdAt between :from and :to
        """)
    BigDecimal computeNetBalance(
            @Param("accountCode") LedgerAccountCode accountCode,
            @Param("from") Instant from,
            @Param("to") Instant to
    );
}
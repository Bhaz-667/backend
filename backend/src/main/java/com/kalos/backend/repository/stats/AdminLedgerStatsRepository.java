package com.kalos.backend.repository.stats;

import com.kalos.backend.entity.TransactionLedger;
import com.kalos.backend.util.LedgerLineDraft;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface AdminLedgerStatsRepository extends Repository<TransactionLedger, UUID> {

    /** Sommes par (côté, compte, devise) des écritures des transactions COMPLETED sur [from, to). Les remboursements en sont exclus. */
    @Query("""
        select new com.kalos.backend.util.LedgerLineDraft(l.entryType, l.accountCode, l.currency, sum(l.amount))
        from TransactionLedger l
        where l.transaction.status = com.kalos.backend.enums.TransactionStatus.COMPLETED
          and l.createdAt >= :from and l.createdAt < :to
        group by l.entryType, l.accountCode, l.currency
        """)
    List<LedgerLineDraft> sumCompleted(@Param("from") Instant from, @Param("to") Instant to);

    /** Même agrégat, ventilé par jour (UTC si hibernate.jdbc.time_zone = UTC, hypothèse H11). */
    @Query("""
        select new com.kalos.backend.repository.stats.DailyLedgerRow(
            year(l.createdAt), month(l.createdAt), day(l.createdAt), l.entryType, l.accountCode, l.currency, sum(l.amount))
        from TransactionLedger l
        where l.transaction.status = com.kalos.backend.enums.TransactionStatus.COMPLETED
          and l.createdAt >= :from and l.createdAt < :to
        group by year(l.createdAt), month(l.createdAt), day(l.createdAt), l.entryType, l.accountCode, l.currency
        """)
    List<DailyLedgerRow> sumCompletedByDay(@Param("from") Instant from, @Param("to") Instant to);

    /** Créances REFUND_PAYABLE nettes par réseau et devise. Le filtrage des soldes positifs est fait côté Java. */
    @Query("""
        select new com.kalos.backend.repository.stats.RefundPayableRow(
            cn.networkCode, l.currency,
            sum(case when l.entryType = com.kalos.backend.enums.LedgerEntryType.CREDIT then l.amount else -l.amount end))
        from TransactionLedger l
        join l.transaction t
        join t.cryptoNetwork cn
        where l.accountCode = com.kalos.backend.enums.LedgerAccountCode.REFUND_PAYABLE
        group by cn.networkCode, l.currency
        """)
    List<RefundPayableRow> openRefundPayable();
}
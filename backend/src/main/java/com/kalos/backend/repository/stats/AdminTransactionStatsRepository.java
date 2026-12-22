package com.kalos.backend.repository.stats;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface AdminTransactionStatsRepository extends Repository<Transaction, UUID> {

    @Query("select new com.kalos.backend.repository.stats.StatusCountRow(t.status, count(t)) from Transaction t group by t.status")
    List<StatusCountRow> countByStatus();

    long countByStatusAndRefundExecutedAtIsNull(TransactionStatus status);

    /** Candidates à la condition MANUAL_REVIEW (peu nombreuses par nature) : évaluées par ManualReviewRule côté Java. */
    List<Transaction> findTop500ByStatusIn(Collection<TransactionStatus> statuses);

    /** Engagements USDT Flux 2 : retraits en cours, par réseau. */
    @Query("""
        select new com.kalos.backend.repository.stats.CommitmentRow(t.cryptoNetwork.networkCode, sum(t.amountUsdt))
        from Transaction t where t.status = com.kalos.backend.enums.TransactionStatus.CRYPTO_PAYOUT_PROCESSING
        group by t.cryptoNetwork.networkCode
        """)
    List<CommitmentRow> usdtPayoutsInProgress();

    /** Engagements FCFA Flux 1 : déboursements en cours. null si aucune ligne. */
    @Query("select sum(t.amountFcfa) from Transaction t where t.status = com.kalos.backend.enums.TransactionStatus.PAYMENT_PROCESSING")
    BigDecimal sumFcfaPaymentProcessing();
}
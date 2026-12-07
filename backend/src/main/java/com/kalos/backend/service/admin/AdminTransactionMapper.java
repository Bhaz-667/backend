package com.kalos.backend.service.admin;

import com.kalos.backend.config.AdminOperationsProperties;
import com.kalos.backend.dto.admin.AdminTransactionDetailResponse;
import com.kalos.backend.dto.admin.AdminTransactionSummaryResponse;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.util.AdminResolutionRules;
import com.kalos.backend.util.ManualReviewRule;
import com.kalos.backend.util.PhoneMasker;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class AdminTransactionMapper {

    private final AdminOperationsProperties operations;
    private final Clock clock;

    public boolean isFlux2(Transaction tx) {
        return tx.getDirection() == TransactionDirection.MOBILE_MONEY_TO_CRYPTO; // H3
    }

    public boolean manualReview(Transaction tx) {
        boolean flux2 = isFlux2(tx);
        Instant since = flux2
            ? firstNonNull(tx.getCryptoPayoutAttemptedAt(), tx.getUpdatedAt())
            : firstNonNull(tx.getPayoutRequestedAt(), tx.getUpdatedAt());
        return ManualReviewRule.isManualReview(flux2, tx.getStatus(), tx.getCryptoPayoutAttemptedAt() != null,
            tx.getPayoutProviderReference() != null, since, Instant.now(clock), operations.getStuckProcessingThreshold());
    }

    public AdminTransactionSummaryResponse toSummary(Transaction tx) {
        boolean executed = tx.getRefundExecutedAt() != null;
        String phone = isFlux2(tx) ? tx.getPayerPhoneNumber() : tx.getDestinationPhoneNumber();
        return new AdminTransactionSummaryResponse(tx.getReference(), tx.getDirection(), tx.getStatus(),
            networkCode(tx), operator(tx), tx.getAmountFcfa(), tx.getAmountUsdt(), PhoneMasker.mask(phone),
            manualReview(tx), AdminResolutionRules.refundState(tx.getStatus(), executed), executed,
            tx.getRefundExecutedAt(), tx.getCreatedAt(), tx.getUpdatedAt());
    }

    public AdminTransactionDetailResponse toDetail(Transaction tx, boolean fullContact, Set<String> actions) {
        boolean executed = tx.getRefundExecutedAt() != null;
        String phone = isFlux2(tx) ? tx.getPayerPhoneNumber() : tx.getDestinationPhoneNumber();
        return new AdminTransactionDetailResponse(tx.getReference(), tx.getDirection(), tx.getStatus(),
            networkCode(tx), operator(tx), tx.getAmountFcfa(), tx.getAmountUsdt(),
            fullContact ? phone : PhoneMasker.mask(phone),
            fullContact ? tx.getReceptionAddress() : null,
            tx.getDepositAddress(), tx.getOnChainTxHash(), tx.getPayoutProviderReference(),
            tx.getCryptoPayoutAttemptedAt() != null, tx.getCryptoPayoutAttemptedAt(), tx.getPayoutRequestedAt(),
            tx.getFailureReason(), manualReview(tx),
            AdminResolutionRules.refundState(tx.getStatus(), executed), executed, tx.getRefundExecutedAt(),
            tx.getRefundProofReference(), tx.getRefundExecutedBy(), actions, tx.getCreatedAt(), tx.getUpdatedAt());
    }

    private String networkCode(Transaction tx) {
        return tx.getCryptoNetworkCode() == null ? null : tx.getCryptoNetworkCode().name(); // H2
    }

    private String operator(Transaction tx) {
        return tx.getMobileMoneyOperator() == null ? null : tx.getMobileMoneyOperator().name(); // H2
    }

    private static Instant firstNonNull(Instant a, Instant b) {
        return a != null ? a : b;
    }
}
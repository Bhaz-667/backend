package com.kalos.backend.repository;

import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.enums.WebhookSource;
import com.kalos.backend.enums.WebhookStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PaymentWebhookLogRepository extends JpaRepository<PaymentWebhookLog, UUID> {

    List<PaymentWebhookLog> findBySourceAndStatus(WebhookSource source, WebhookStatus status);

    List<PaymentWebhookLog> findByTransactionIdOrderByReceivedAtAsc(UUID transactionId);

    List<PaymentWebhookLog> findByTransactionIdOrderByCreatedAtAsc(UUID transactionId);

    List<PaymentWebhookLog> findByStatusOrderByReceivedAtAsc(WebhookStatus status);

    long countBySourceAndStatus(WebhookSource source, WebhookStatus status);
}
package com.kalos.backend.service.impl;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.PayoutAggregator;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.MobileMoneyPayoutService;
import com.kalos.backend.service.PayoutExecutionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Instant;

/**
 * Volontairement NON transactionnel : chaque accès base passe par un TransactionTemplate court,
 * les appels HTTP se font sans verrou. Ordre : (1) lire l'état, (2) créer l'ordre chez PayDunya,
 * (3) enregistrer le jeton, (4) soumettre. Un échec ambigu à l'étape 4 est levé par la
 * réconciliation grâce au jeton déjà persisté.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PayoutExecutionServiceImpl implements PayoutExecutionService {

    private final TransactionRepository transactionRepository;
    private final MobileMoneyPayoutService mobileMoneyPayoutService;
    private final TransactionSettlementSupport settlement;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    private record PayoutPlan(String reference, String token, long amountFcfa, String phone, MobileMoneyOperator operator) {
    }

    @Override
    public void executePayout(String transactionReference) {
        PayoutPlan plan = transactionTemplate.execute(status -> buildPlan(transactionReference));
        if (plan == null) {
            return; // introuvable, déjà réglé, ou montant invalide (déjà traité)
        }

        String token = plan.token();
        if (token == null) {
            try {
                token = mobileMoneyPayoutService.createPayoutOrder(
                        plan.reference(), plan.amountFcfa(), plan.phone(), plan.operator());
            } catch (ExternalProviderException ex) {
                // Aucun fonds n'est parti : la réconciliation retentera, puis remboursera au seuil dur.
                log.error("Création de l'ordre de versement impossible pour {} : {}", plan.reference(), ex.getMessage());
                return;
            }

            final String newToken = token;
            Boolean stored = transactionTemplate.execute(status -> storeToken(plan.reference(), newToken));
            if (!Boolean.TRUE.equals(stored)) {
                log.warn("Jeton non enregistré pour {} (transaction réglée ou jeton déjà posé) : soumission abandonnée",
                        plan.reference());
                return;
            }
        }

        try {
            mobileMoneyPayoutService.submitPayoutOrder(plan.reference(), token);
            log.info("Versement soumis à PayDunya pour {}", plan.reference());
        } catch (ExternalProviderException ex) {
            // Ambigu : les fonds sont peut-être partis. La réconciliation relèvera le statut via le jeton.
            log.warn("Soumission ambiguë pour {} : {}. Statut à relever par la réconciliation.",
                    plan.reference(), ex.getMessage());
        }
    }

    private PayoutPlan buildPlan(String reference) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getStatus() != TransactionStatus.PAYMENT_PROCESSING) {
            return null;
        }
        long amount;
        try {
            amount = t.getNetPayoutFcfa().longValueExact();
        } catch (ArithmeticException ex) {
            settlement.refund(t, "Montant net non entier (" + t.getNetPayoutFcfa() + ") : versement impossible");
            return null;
        }
        return new PayoutPlan(t.getReference(), t.getPayoutProviderReference(), amount,
                t.getDestinationPhoneNumber(), t.getMobileMoneyOperator());
    }

    private boolean storeToken(String reference, String token) {
        Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
        if (t == null || t.getStatus() != TransactionStatus.PAYMENT_PROCESSING) {
            return false;
        }
        if (t.getPayoutProviderReference() != null && !t.getPayoutProviderReference().equals(token)) {
            return false; // un autre appel a déjà posé un jeton : on ne soumet jamais deux ordres
        }
        t.setPayoutAggregator(PayoutAggregator.PAYDUNYA);
        t.setPayoutProviderReference(token);
        if (t.getPayoutRequestedAt() == null) {
            t.setPayoutRequestedAt(Instant.now(clock));
        }
        transactionRepository.save(t);
        return true;
    }
}
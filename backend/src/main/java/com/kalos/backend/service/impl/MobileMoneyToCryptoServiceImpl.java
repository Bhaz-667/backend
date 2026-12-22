package com.kalos.backend.service.impl;

import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import com.kalos.backend.dto.request.MobileMoneyToCryptoInitiateRequest;
import com.kalos.backend.dto.request.MobileMoneyToCryptoQuoteRequest;
import com.kalos.backend.dto.response.MobileMoneyToCryptoInitiationResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoQuoteResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.CryptoNetworkUnavailableException;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.exception.InvalidReceptionAddressException;
import com.kalos.backend.exception.MobileMoneyCollectionRefusedException;
import com.kalos.backend.exception.ResourceNotFoundException;
import com.kalos.backend.mapper.MobileMoneyToCryptoMapper;
import com.kalos.backend.repository.CryptoNetworkRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.BlacklistService;
import com.kalos.backend.service.ExchangeRateService;
import com.kalos.backend.service.MobileMoneyCollectionService;
import com.kalos.backend.service.MobileMoneyToCryptoService;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.TransactionAmountBoundsValidator;
import com.kalos.backend.util.CryptoAddressValidator;
import com.kalos.backend.util.Flow2QuoteCalculator;
import com.kalos.backend.util.Flow2QuoteCalculator.Flow2Quote;
import com.kalos.backend.util.MobileMoneyOperatorDetector;
import com.kalos.backend.util.TransactionReferenceGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Volontairement NON transactionnel au niveau de la classe : chaque écriture passe par un TransactionTemplate court
 * et les appels HTTP PayDunya se font sans verrou. Ordre de l'initiation :
 *  1. persister la transaction (AWAITING_MOBILE_MONEY_PAYMENT) ;  2. créer la facture ; 3. enregistrer le jeton ;
 *  4. pousser la demande de paiement.
 * Aucun FCFA n'est débité avant l'étape 4 : un échec aux étapes 2 et 3, ou un refus net à l'étape 4, passe la
 * transaction en FAILED en toute sécurité. Un échec ambigu à l'étape 4 la laisse en attente : la réconciliation tranche.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MobileMoneyToCryptoServiceImpl implements MobileMoneyToCryptoService {

    private static final String USDT = "USDT";
    private static final String XOF = "XOF";
    private static final int MAX_REFERENCE_GENERATION_ATTEMPTS = 5;

    private final CryptoNetworkRepository cryptoNetworkRepository;
    private final TransactionRepository transactionRepository;
    private final ExchangeRateService exchangeRateService;
    private final SystemConfigService systemConfigService;
    private final BlacklistService blacklistService;
    private final TransactionAmountBoundsValidator amountBoundsValidator;
    private final MobileMoneyCollectionService collectionService;
    private final Flow2SettlementSupport settlement;
    private final MobileMoneyToCryptoMapper mapper;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;
    private final Environment environment;

    @Override
    public MobileMoneyToCryptoQuoteResponse computeQuote(MobileMoneyToCryptoQuoteRequest request) {
        amountBoundsValidator.assertWithinBounds(request.amountFcfa());
        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        BigDecimal rate = exchangeRateService.getActiveRateValue(USDT, XOF);
        Flow2Quote quote = computeFinancials(request.amountFcfa(), rate, network);

        return new MobileMoneyToCryptoQuoteResponse(
                request.amountFcfa(), network.getNetworkCode(), rate, quote.grossUsdt(), quote.commissionUsdt(),
                quote.commissionFcfa(), quote.networkFeeUsdt(), quote.netUsdt());
    }

    @Override
    public MobileMoneyToCryptoInitiationResponse initiate(MobileMoneyToCryptoInitiateRequest request,
                                                          String originIpAddress, String userAgent) {
        // 1. Anti-fraude et validations AVANT toute écriture.
        blacklistService.assertPhoneNumberAllowed(request.payerPhoneNumber());
        blacklistService.assertWalletAddressAllowed(request.receptionAddress());
        blacklistService.assertIpAddressAllowed(originIpAddress);

        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        boolean allowLtctTestnet = environment.acceptsProfiles(Profiles.of("mock-mm"));
        if (!CryptoAddressValidator.isValid(network.getNetworkCode(), request.receptionAddress(), allowLtctTestnet)) {
            throw new InvalidReceptionAddressException(network.getDisplayName());
        }
        amountBoundsValidator.assertWithinBounds(request.amountFcfa());
        MobileMoneyOperator operator = MobileMoneyOperatorDetector.detect(request.payerPhoneNumber());

        // 2. Taux figé (échoue en 503 s'il est périmé) et montants.
        ExchangeRate activeRate = exchangeRateService.getActiveRate(USDT, XOF);
        Flow2Quote quote = computeFinancials(request.amountFcfa(), activeRate.getRate(), network);
        long amountFcfa = request.amountFcfa().longValueExact();

        // 3. Persistance (transaction courte).
        String reference = transactionTemplate.execute(status -> {
            Transaction t = new Transaction();
            t.setReference(generateUniqueReference());
            t.setStatus(TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT);
            t.setDirection(TransactionDirection.MOBILE_MONEY_TO_CRYPTO);
            t.setAmountFcfa(request.amountFcfa());
            t.setAmountUsdt(quote.grossUsdt());
            t.setExchangeRateApplied(activeRate.getRate());
            t.setCommissionFcfa(quote.commissionFcfa());
            t.setCommissionUsdt(quote.commissionUsdt());
            t.setNetPayoutUsdt(quote.netUsdt());
            t.setCryptoNetwork(network);
            t.setReceptionAddress(request.receptionAddress());
            t.setPayerPhoneNumber(request.payerPhoneNumber());
            t.setMobileMoneyOperator(operator);
            t.setCurrentConfirmations(0);
            t.setCollectRequestedAt(Instant.now(clock));
            t.setExpiresAt(Instant.now(clock).plus(systemConfigService.getMobileMoneyPaymentTimeoutMinutes(), ChronoUnit.MINUTES));
            t.setOriginIpAddress(originIpAddress);
            t.setUserAgent(userAgent);
            return transactionRepository.save(t).getReference();
        });

        // 4. Facture de collecte (aucun débit à ce stade).
        String token;
        try {
            token = collectionService.createCollection(reference, amountFcfa, "Achat USDT KALOS " + reference);
        } catch (ExternalProviderException ex) {
            log.error("Création de la collecte impossible pour {} : {}", reference, ex.getMessage());
            failIfAwaiting(reference, "Création de la collecte impossible");
            throw unavailable();
        }

        // 5. Enregistrement du jeton AVANT la demande de paiement : permet de relire le statut en cas d'ambiguïté.
        transactionTemplate.executeWithoutResult(status -> {
            Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElseThrow();
            t.setCollectToken(token);
            transactionRepository.save(t);
        });

        // 6. Demande de paiement sur le téléphone du payeur.
        try {
            boolean accepted = collectionService.requestPayment(reference, token, request.payerPhoneNumber(), operator);
            if (!accepted) {
                failIfAwaiting(reference, "Demande de paiement refusée par l'opérateur");
                throw new MobileMoneyCollectionRefusedException();
            }
            transactionTemplate.executeWithoutResult(status -> {
                Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElseThrow();
                if (t.getStatus() == TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT) {
                    settlement.markPaymentDetected(t);
                }
            });
        } catch (ExternalProviderException ex) {
            // AMBIGU : la demande est peut-être arrivée sur le téléphone. On laisse en attente ; la réconciliation tranche.
            log.warn("Demande de paiement ambiguë pour {} : {}", reference, ex.getMessage());
        }

        return transactionTemplate.execute(status ->
                mapper.toInitiationResponse(transactionRepository.findByReference(reference).orElseThrow()));
    }

    @Override
    @Transactional(readOnly = true)
    public MobileMoneyToCryptoStatusResponse getStatusByReference(String reference) {
        Transaction t = transactionRepository.findByReference(reference)
                .filter(tx -> tx.getDirection() == TransactionDirection.MOBILE_MONEY_TO_CRYPTO)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune transaction trouvée pour la référence " + reference));
        return mapper.toStatusResponse(t);
    }

    private Flow2Quote computeFinancials(BigDecimal amountFcfa, BigDecimal rate, CryptoNetwork network) {
        return Flow2QuoteCalculator.compute(amountFcfa, rate, systemConfigService.getCommissionRatePercent(),
                network.getEstimatedNetworkFee(), systemConfigService.isFlow2NetworkFeeDeducted());
    }

    private void failIfAwaiting(String reference, String reason) {
        transactionTemplate.executeWithoutResult(status -> {
            Transaction t = transactionRepository.findByReferenceForUpdate(reference).orElse(null);
            if (t != null && t.getStatus() == TransactionStatus.AWAITING_MOBILE_MONEY_PAYMENT) {
                settlement.fail(t, reason);
            }
        });
    }

    private ExternalProviderException unavailable() {
        return new ExternalProviderException("Paiement", "Service de paiement momentanément indisponible");
    }

    private CryptoNetwork resolveActiveNetwork(com.kalos.backend.enums.CryptoNetworkCode code) {
        CryptoNetwork network = cryptoNetworkRepository.findByNetworkCode(code)
                .orElseThrow(() -> new CryptoNetworkUnavailableException(code.name()));
        if (!Boolean.TRUE.equals(network.getIsActive())) {
            throw new CryptoNetworkUnavailableException(code.name());
        }
        return network;
    }

    private String generateUniqueReference() {
        for (int attempt = 0; attempt < MAX_REFERENCE_GENERATION_ATTEMPTS; attempt++) {
            String candidate = TransactionReferenceGenerator.generate();
            if (!transactionRepository.existsByReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Impossible de générer une référence unique");
    }
}
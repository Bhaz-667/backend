package com.kalos.backend.service.impl;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.enums.TransactionDirection;
import com.kalos.backend.enums.TransactionStatus;
import com.kalos.backend.exception.CryptoNetworkUnavailableException;
import com.kalos.backend.exception.ResourceNotFoundException;
import com.kalos.backend.exception.TransactionAmountOutOfRangeException;
import com.kalos.backend.mapper.TransactionMapper;
import com.kalos.backend.repository.CryptoNetworkRepository;
import com.kalos.backend.repository.TransactionRepository;
import com.kalos.backend.service.BlacklistService;
import com.kalos.backend.service.DepositAddressAllocationService;
import com.kalos.backend.service.ExchangeRateService;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.service.TransactionService;
import com.kalos.backend.util.MobileMoneyOperatorDetector;
import com.kalos.backend.util.TransactionReferenceGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * POLITIQUE DE COMMISSION (V6) : abroge la politique "0 frais". KALOS prélève 1% de
 * commission, calculée sur le montant brut saisi (amountFcfa), dans les deux sens de
 * transaction. Seul CRYPTO_TO_MOBILE_MONEY est opérationnel à ce stade (direction figée en
 * dur jusqu'à l'introduction du DTO Flux 2 en Phase E).
 *
 * RÈGLE DES BORNES (inchangée) : 100 - 200 000 FCFA sur le montant BRUT saisi, contrôlé en
 * tout premier, avant tout calcul de commission ou appel externe.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionServiceImpl implements TransactionService {

    private static final String USDT = "USDT";
    private static final String XOF = "XOF";
    private static final int MAX_REFERENCE_GENERATION_ATTEMPTS = 5;

    private final TransactionRepository transactionRepository;
    private final CryptoNetworkRepository cryptoNetworkRepository;
    private final ExchangeRateService exchangeRateService;
    private final SystemConfigService systemConfigService;
    private final BlacklistService blacklistService;
    private final DepositAddressAllocationService depositAddressAllocationService;
    private final TransactionMapper transactionMapper;

    @Override
    @Transactional(readOnly = true)
    public TransactionQuoteResponse computeQuote(TransactionQuoteRequest request) {
        validateAmountWithinDynamicBounds(request.amountFcfa());

        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        BigDecimal rate = exchangeRateService.getActiveRateValue(USDT, XOF);
        FinancialBreakdown breakdown = computeFinancials(request.amountFcfa(), rate);

        return new TransactionQuoteResponse(
                request.amountFcfa(),
                network.getNetworkCode(),
                rate,
                breakdown.amountUsdt(),
                network.getEstimatedNetworkFee(),
                breakdown.commissionFcfa(),
                breakdown.netPayoutFcfa()
        );
    }

    @Override
    @Transactional
    public TransactionInitiationResponse initiateTransaction(
            InitiateTransactionRequest request,
            String originIpAddress,
            String userAgent
    ) {
        validateAmountWithinDynamicBounds(request.amountFcfa());

        MobileMoneyOperator detectedOperator = MobileMoneyOperatorDetector.detect(request.destinationPhoneNumber());

        blacklistService.assertPhoneNumberAllowed(request.destinationPhoneNumber());
        blacklistService.assertIpAddressAllowed(originIpAddress);

        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        ExchangeRate activeRate = exchangeRateService.getActiveRate(USDT, XOF);
        FinancialBreakdown breakdown = computeFinancials(request.amountFcfa(), activeRate.getRate());

        String depositAddress = depositAddressAllocationService.allocateDepositAddress(network);
        int depositTimeoutMinutes = systemConfigService.getDepositTimeoutMinutes();

        Transaction transaction = new Transaction();
        transactionMapper.applyRequestFields(request, transaction);

        transaction.setReference(generateUniqueReference());
        transaction.setStatus(TransactionStatus.AWAITING_DEPOSIT);
        // Direction figée en dur : seul le sens Crypto -> Mobile Money est câblé jusqu'à la
        // Phase E, qui introduira le DTO et le branchement du second sens.
        transaction.setDirection(TransactionDirection.CRYPTO_TO_MOBILE_MONEY);
        transaction.setCryptoNetwork(network);
        transaction.setAmountUsdt(breakdown.amountUsdt());
        transaction.setExchangeRateApplied(activeRate.getRate());
        transaction.setCommissionFcfa(breakdown.commissionFcfa());
        transaction.setCommissionUsdt(breakdown.commissionUsdt());
        transaction.setNetPayoutFcfa(breakdown.netPayoutFcfa());
        transaction.setMobileMoneyOperator(detectedOperator);
        transaction.setDepositAddress(depositAddress);
        transaction.setRequiredConfirmations(network.getConfirmationsRequired());
        transaction.setCurrentConfirmations(0);
        transaction.setExpiresAt(Instant.now().plus(depositTimeoutMinutes, ChronoUnit.MINUTES));
        transaction.setOriginIpAddress(originIpAddress);
        transaction.setUserAgent(userAgent);

        Transaction saved = transactionRepository.save(transaction);

        log.info("Transaction {} initiée : {} FCFA bruts, commission {} FCFA, bénéficiaire reçoit {} FCFA -> {} USDT sur {} (adresse {})",
                saved.getReference(), saved.getAmountFcfa(), saved.getCommissionFcfa(), saved.getNetPayoutFcfa(),
                saved.getAmountUsdt(), network.getNetworkCode(), depositAddress);

        return transactionMapper.toInitiationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionStatusResponse getStatusByReference(String reference) {
        Transaction transaction = transactionRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune transaction trouvée pour la référence " + reference));
        return transactionMapper.toStatusResponse(transaction);
    }

    @Override
    @Transactional
    public int expireStaleAwaitingDepositTransactions() {
        List<Transaction> candidates = transactionRepository
                .findByStatusAndExpiresAtBefore(TransactionStatus.AWAITING_DEPOSIT, Instant.now());

        int expiredCount = 0;
        for (Transaction candidate : candidates) {
            Transaction locked = transactionRepository.findByReferenceForUpdate(candidate.getReference()).orElse(null);
            if (locked == null
                    || locked.getStatus() != TransactionStatus.AWAITING_DEPOSIT
                    || locked.getExpiresAt() == null
                    || locked.getExpiresAt().isAfter(Instant.now())) {
                continue;
            }

            locked.setStatus(TransactionStatus.EXPIRED);
            transactionRepository.save(locked);
            expiredCount++;
            log.info("Transaction {} expirée : aucun dépôt reçu avant {}", locked.getReference(), locked.getExpiresAt());
        }
        return expiredCount;
    }

    private CryptoNetwork resolveActiveNetwork(CryptoNetworkCode networkCode) {
        CryptoNetwork network = cryptoNetworkRepository.findByNetworkCode(networkCode)
                .orElseThrow(() -> new CryptoNetworkUnavailableException(networkCode.name()));
        if (!Boolean.TRUE.equals(network.getIsActive())) {
            throw new CryptoNetworkUnavailableException(networkCode.name());
        }
        return network;
    }

    /**
     * Le contrôle d'autorité porte sur le montant BRUT saisi (amountFcfa), indépendamment
     * de la commission — "Min 100 FCFA, Max 200 000 FCFA" s'applique à ce que l'utilisateur
     * saisit, pas au montant net après commission.
     */
    private void validateAmountWithinDynamicBounds(BigDecimal amountFcfa) {
        BigDecimal min = systemConfigService.getMinTransactionAmountFcfa();
        BigDecimal max = systemConfigService.getMaxTransactionAmountFcfa();
        if (amountFcfa.compareTo(min) < 0 || amountFcfa.compareTo(max) > 0) {
            throw new TransactionAmountOutOfRangeException(amountFcfa, min, max);
        }
    }

    private FinancialBreakdown computeFinancials(BigDecimal amountFcfa, BigDecimal rate) {
        BigDecimal amountUsdt = amountFcfa.divide(rate, 6, RoundingMode.HALF_UP);

        BigDecimal commissionRatePercent = systemConfigService.getCommissionRatePercent();
        BigDecimal commissionFcfa = amountFcfa
                .multiply(commissionRatePercent)
                .divide(BigDecimal.valueOf(100), 0, RoundingMode.HALF_UP);
        BigDecimal commissionUsdt = commissionFcfa.divide(rate, 6, RoundingMode.HALF_UP);

        BigDecimal netPayoutFcfa = amountFcfa.subtract(commissionFcfa);

        return new FinancialBreakdown(amountUsdt, commissionFcfa, commissionUsdt, netPayoutFcfa);
    }

    private String generateUniqueReference() {
        for (int attempt = 0; attempt < MAX_REFERENCE_GENERATION_ATTEMPTS; attempt++) {
            String candidate = TransactionReferenceGenerator.generate();
            if (!transactionRepository.existsByReference(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "Impossible de générer une référence de transaction unique après "
                        + MAX_REFERENCE_GENERATION_ATTEMPTS + " tentatives");
    }

    private record FinancialBreakdown(
            BigDecimal amountUsdt,
            BigDecimal commissionFcfa,
            BigDecimal commissionUsdt,
            BigDecimal netPayoutFcfa
    ) {
    }
}
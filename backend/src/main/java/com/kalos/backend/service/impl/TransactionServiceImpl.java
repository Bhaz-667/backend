package com.kalos.backend.service.impl;

import com.kalos.backend.entity.ExchangeRate;
import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.CryptoNetworkCode;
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
import com.kalos.backend.util.TransactionReferenceGenerator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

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
        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        validateAmountWithinDynamicBounds(request.amountFcfa());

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
        // 1. Anti-fraude : on bloque avant toute écriture en base.
        blacklistService.assertPhoneNumberAllowed(request.destinationPhoneNumber());
        blacklistService.assertIpAddressAllowed(originIpAddress);

        // 2. Résolution et validation des références métier.
        CryptoNetwork network = resolveActiveNetwork(request.cryptoNetworkCode());
        validateAmountWithinDynamicBounds(request.amountFcfa());
        ExchangeRate activeRate = exchangeRateService.getActiveRate(USDT, XOF);
        FinancialBreakdown breakdown = computeFinancials(request.amountFcfa(), activeRate.getRate());

        // 3. Allocation de l'adresse de dépôt (port — Étape 6 pour l'implémentation réelle).
        String depositAddress = depositAddressAllocationService.allocateDepositAddress(network);
        int depositTimeoutMinutes = systemConfigService.getDepositTimeoutMinutes();

        // 4. Construction et persistance de l'entité pivot.
        Transaction transaction = new Transaction();
        transactionMapper.applyRequestFields(request, transaction);

        transaction.setReference(generateUniqueReference());
        transaction.setStatus(TransactionStatus.AWAITING_DEPOSIT);
        transaction.setCryptoNetwork(network);
        transaction.setAmountUsdt(breakdown.amountUsdt());
        transaction.setExchangeRateApplied(activeRate.getRate());
        transaction.setCommissionFcfa(breakdown.commissionFcfa());
        transaction.setNetPayoutFcfa(breakdown.netPayoutFcfa());
        transaction.setDepositAddress(depositAddress);
        transaction.setRequiredConfirmations(network.getConfirmationsRequired());
        transaction.setCurrentConfirmations(0);
        transaction.setExpiresAt(Instant.now().plus(depositTimeoutMinutes, ChronoUnit.MINUTES));
        transaction.setOriginIpAddress(originIpAddress);
        transaction.setUserAgent(userAgent);

        Transaction saved = transactionRepository.save(transaction);

        log.info("Transaction {} initiée : {} FCFA -> {} USDT sur {} (adresse {})",
                saved.getReference(), saved.getAmountFcfa(), saved.getAmountUsdt(),
                network.getNetworkCode(), depositAddress);

        return transactionMapper.toInitiationResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public TransactionStatusResponse getStatusByReference(String reference) {
        Transaction transaction = transactionRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Aucune transaction trouvée pour la référence " + reference));
        return transactionMapper.toStatusResponse(transaction);
    }

    // --- Helpers privés ---

    private CryptoNetwork resolveActiveNetwork(CryptoNetworkCode networkCode) {
        CryptoNetwork network = cryptoNetworkRepository.findByNetworkCode(networkCode)
                .orElseThrow(() -> new CryptoNetworkUnavailableException(networkCode.name()));
        if (!Boolean.TRUE.equals(network.getIsActive())) {
            throw new CryptoNetworkUnavailableException(networkCode.name());
        }
        return network;
    }

    /**
     * Recontrôle dynamique des bornes de montant : les annotations @DecimalMin/@DecimalMax
     * du DTO (Étape 3) figent des limites statiques codées à la compilation. Ce contrôle-ci
     * relit SystemConfig et fait foi si un admin resserre les bornes sans redéploiement
     * (défense en profondeur, ceinture et bretelles).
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
                .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);

        BigDecimal netPayoutFcfa = amountFcfa.subtract(commissionFcfa);

        return new FinancialBreakdown(amountUsdt, commissionFcfa, netPayoutFcfa);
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

    private record FinancialBreakdown(BigDecimal amountUsdt, BigDecimal commissionFcfa, BigDecimal netPayoutFcfa) {
    }
}
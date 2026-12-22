package com.kalos.backend.client.coinpayments;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.config.CoinPaymentsProperties;
import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.service.CryptoWithdrawalService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
@Slf4j
public class CoinPaymentsCryptoWithdrawalServiceImpl implements CryptoWithdrawalService {

    private final CoinPaymentsClient client;
    private final CoinPaymentsProperties properties;

    @Override
    public String createWithdrawal(String transactionReference, CryptoNetworkCode network, BigDecimal amountUsdt, String address) {
        String currency = CoinPaymentsCurrencyCodeMapper.toCoinPaymentsCode(network, properties.getCoinCodes());
        // Troncature (DOWN) : on n'envoie jamais plus que le net calculé.
        String amount = amountUsdt.setScale(6, RoundingMode.DOWN).toPlainString();
        return client.createWithdrawal(currency, amount, address, transactionReference);
    }

    @Override
    public WithdrawalInfo getWithdrawalInfo(String withdrawalId) {
        try {
            JsonNode result = client.getWithdrawalInfo(withdrawalId);
            int code = result.path("status").asInt(Integer.MIN_VALUE);
            WithdrawalStatus status = switch (code) {
                case 2 -> WithdrawalStatus.COMPLETED;
                case -1 -> WithdrawalStatus.CANCELLED;
                case 0 -> WithdrawalStatus.AWAITING_CONFIRMATION;
                case 1 -> WithdrawalStatus.PENDING;
                default -> WithdrawalStatus.UNKNOWN;
            };
            String txHash = result.path("send_txid").asText("");
            return new WithdrawalInfo(status, txHash.isBlank() ? null : txHash);
        } catch (ExternalProviderException ex) {
            log.warn("Lecture du retrait {} impossible : {}", withdrawalId, ex.getMessage());
            return WithdrawalInfo.unknown();
        }
    }
}
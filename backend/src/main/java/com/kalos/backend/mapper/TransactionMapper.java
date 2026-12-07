package com.kalos.backend.mapper;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring", uses = CryptoNetworkMapper.class)
public interface TransactionMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "reference", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "direction", ignore = true)
    @Mapping(target = "amountUsdt", ignore = true)
    @Mapping(target = "exchangeRateApplied", ignore = true)
    @Mapping(target = "commissionFcfa", ignore = true)
    @Mapping(target = "commissionUsdt", ignore = true)
    @Mapping(target = "netPayoutFcfa", ignore = true)
    @Mapping(target = "cryptoNetwork", ignore = true)
    @Mapping(target = "depositAddress", ignore = true)
    @Mapping(target = "onChainTxHash", ignore = true)
    @Mapping(target = "currentConfirmations", ignore = true)
    @Mapping(target = "requiredConfirmations", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "mobileMoneyOperator", ignore = true)
    @Mapping(target = "payoutAggregator", ignore = true)
    @Mapping(target = "payoutProviderReference", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "failureReason", ignore = true)
    @Mapping(target = "originIpAddress", ignore = true)
    @Mapping(target = "userAgent", ignore = true)
    @Mapping(target = "ledgerEntries", ignore = true)
    @Mapping(target = "webhookLogs", ignore = true)
    void applyRequestFields(InitiateTransactionRequest request, @MappingTarget Transaction transaction);

    TransactionInitiationResponse toInitiationResponse(Transaction transaction);

    TransactionStatusResponse toStatusResponse(Transaction transaction);

    default CryptoNetwork mapCryptoNetworkResponseBack(CryptoNetwork network) {
        return network;
    }
}
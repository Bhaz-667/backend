package com.kalos.backend.mapper;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.Transaction;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Conversion entre l'entité pivot Transaction et ses différentes représentations publiques.
 * S'appuie sur CryptoNetworkMapper pour la conversion imbriquée de la relation crypto_network_id.
 *
 * Aucune méthode ne construit l'entité Transaction de A à Z depuis la requête : la création
 * réelle implique une résolution de CryptoNetwork, un calcul de taux et une génération
 * d'adresse de dépôt, qui relèvent de la logique métier du service (Étape 4), pas du mapper.
 * On expose ici uniquement une méthode d'enrichissement partiel, volontairement limitée
 * aux champs directement recopiables depuis la requête.
 */
@Mapper(componentModel = "spring", uses = CryptoNetworkMapper.class)
public interface TransactionMapper {

    /**
     * Recopie dans une entité Transaction existante (déjà instanciée par le service, avec son
     * CryptoNetwork déjà résolu) les champs bruts issus de la requête d'initiation.
     * Les champs calculés (amountUsdt, exchangeRateApplied, depositAddress, status, expiresAt...)
     * sont volontairement ignorés ici et doivent être positionnés explicitement par le service.
     */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "reference", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "amountUsdt", ignore = true)
    @Mapping(target = "exchangeRateApplied", ignore = true)
    @Mapping(target = "commissionFcfa", ignore = true)
    @Mapping(target = "netPayoutFcfa", ignore = true)
    @Mapping(target = "cryptoNetwork", ignore = true)
    @Mapping(target = "depositAddress", ignore = true)
    @Mapping(target = "onChainTxHash", ignore = true)
    @Mapping(target = "currentConfirmations", ignore = true)
    @Mapping(target = "requiredConfirmations", ignore = true)
    @Mapping(target = "expiresAt", ignore = true)
    @Mapping(target = "payoutAggregator", ignore = true)
    @Mapping(target = "payoutProviderReference", ignore = true)
    @Mapping(target = "completedAt", ignore = true)
    @Mapping(target = "failureReason", ignore = true)
    @Mapping(target = "originIpAddress", ignore = true)
    @Mapping(target = "userAgent", ignore = true)
    @Mapping(target = "ledgerEntries", ignore = true)
    @Mapping(target = "webhookLogs", ignore = true)
    void applyRequestFields(InitiateTransactionRequest request, @MappingTarget Transaction transaction);

    /** Vue "Validation" : ce que le client reçoit juste après l'initiation. */
    TransactionInitiationResponse toInitiationResponse(Transaction transaction);

    /** Vue "Suivi" : ce que le client reçoit en polling sur l'état d'avancement. */
    TransactionStatusResponse toStatusResponse(Transaction transaction);

    /** Utilitaire interne pour désambiguïser explicitement la conversion du réseau imbriqué. */
    default CryptoNetwork mapCryptoNetworkResponseBack(CryptoNetwork network) {
        return network;
    }
}
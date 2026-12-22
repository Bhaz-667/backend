package com.kalos.backend.client.coinpayments;

import com.kalos.backend.client.coinpayments.dto.CoinPaymentsAddressResult;
import com.kalos.backend.config.CoinPaymentsProperties;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.service.DepositAddressAllocationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

/**
 * Implémentation réelle du port DepositAddressAllocationService, connectée à CoinPayments.
 * Annotée @Primary : remplace ProvisionalDepositAddressAllocationServiceImpl (Étape 4) comme
 * bean résolu par défaut, sans qu'aucune ligne de TransactionServiceImpl n'ait à changer —
 * c'est exactement le bénéfice attendu de l'architecture hexagonale posée à l'étape 4.
 */
@Service
@Primary
@RequiredArgsConstructor
@Slf4j
public class CoinPaymentsDepositAddressAllocationServiceImpl implements DepositAddressAllocationService {

    private final CoinPaymentsClient coinPaymentsClient;
    private final CoinPaymentsProperties properties;

    @Override
    public String allocateDepositAddress(CryptoNetwork cryptoNetwork) {
        String currencyCode = CoinPaymentsCurrencyCodeMapper.toCoinPaymentsCode(
                cryptoNetwork.getNetworkCode(), properties.getCoinCodes());

        try {
            CoinPaymentsAddressResult result = coinPaymentsClient.getCallbackAddress(currencyCode);
            log.info("Adresse de dépôt CoinPayments allouée pour {} : {}", currencyCode, result.address());
            return result.address();
        } catch (ExternalProviderException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ExternalProviderException("CoinPayments",
                    "Allocation d'adresse de dépôt impossible pour " + currencyCode, ex);
        }
    }
}
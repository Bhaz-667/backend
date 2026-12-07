package com.kalos.backend.service.admin.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.client.coinpayments.CoinPaymentsClient;
import com.kalos.backend.config.AdminMonitoringProperties;
import com.kalos.backend.exception.ExternalProviderException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CoinPaymentsBalanceAdapter implements CryptoBalanceGateway {

    private final CoinPaymentsClient client;
    private final AdminMonitoringProperties properties;

    @Override
    public Map<String, BigDecimal> availableBalances() {
        JsonNode result = client.getBalances();
        Map<String, BigDecimal> balances = new LinkedHashMap<>();
        for (Map.Entry<String, String> e : properties.getCoinCodes().entrySet()) {
            JsonNode coin = result.path(e.getValue());
            // Code absent malgré all=1 : la pièce n'existe pas sur le compte, donc aucun solde utilisable (0).
            String raw = coin.isMissingNode() ? "0" : coin.path("balancef").asText("");
            try {
                balances.put(e.getKey(), new BigDecimal(raw.trim()));
            } catch (NumberFormatException ex) {
                throw new ExternalProviderException("CoinPayments", "Solde illisible pour " + e.getValue());  // ALIGN-C1
            }
        }
        return balances;
    }
}
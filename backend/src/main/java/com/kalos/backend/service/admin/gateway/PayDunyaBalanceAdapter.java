package com.kalos.backend.service.admin.gateway;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.client.paydunya.PayDunyaClient;                              // ALIGN-D1 : package
import com.kalos.backend.exception.ExternalProviderException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class PayDunyaBalanceAdapter implements MobileMoneyBalanceGateway {

    private final PayDunyaClient client;

    @Override
    public BigDecimal availableBalanceXof() {
        // ALIGN-D1 : GET /api/v2/disburse/check-balance. La méthode du client est à créer ou à nommer selon votre code,
        // sur le modèle de vos appels Disburse (mêmes en-têtes d'authentification, mêmes timeouts).
        JsonNode response = client.checkDisburseBalance();
        // ALIGN-D1 : nom du champ du solde. Je n'ai pas pu confirmer le format de la réponse : à vérifier en sandbox.
        // Échec fermé : un champ absent ou non numérique donne « fournisseur indisponible », jamais un solde inventé.
        JsonNode balance = response.path("balance");
        try {
            return new BigDecimal(balance.asText("").trim());
        } catch (NumberFormatException e) {
            throw new ExternalProviderException("PayDunya", "Solde de déboursement illisible");   // ALIGN-C1
        }
    }
}
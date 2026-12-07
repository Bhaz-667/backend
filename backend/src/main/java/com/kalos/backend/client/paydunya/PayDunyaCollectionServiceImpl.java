package com.kalos.backend.client.paydunya;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.client.paydunya.dto.PayDunyaConfirmResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaCreateInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaCreateInvoiceResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaMoovTogoRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaSoftPayResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaTMoneyRequest;
import com.kalos.backend.config.PayDunyaProperties;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.service.CollectionStatus;
import com.kalos.backend.service.CollectionStatusResult;
import com.kalos.backend.service.MobileMoneyCollectionService;
import com.kalos.backend.util.PhoneNumberUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayDunyaCollectionServiceImpl implements MobileMoneyCollectionService {

    private static final String SUCCESS_CODE = "00";

    private final PayDunyaCollectClient client;
    private final PayDunyaProperties properties;

    @Override
    public String createCollection(String transactionReference, long amountFcfa, String description) {
        PayDunyaCreateInvoiceResponse response = client.createInvoice(new PayDunyaCreateInvoiceRequest(
                new PayDunyaCreateInvoiceRequest.Invoice(amountFcfa, description),
                new PayDunyaCreateInvoiceRequest.Store(properties.getStoreName()),
                Map.of("reference", transactionReference),
                new PayDunyaCreateInvoiceRequest.Actions(properties.getCollectCallbackUrl())
        ));

        if (response == null || !isSuccess(response.responseCode())
                || response.token() == null || response.token().isBlank()) {
            // Détail loggué côté serveur uniquement ; le message d'exception reste générique.
            log.error("Facture de collecte refusée pour {} (code={}, texte={})", transactionReference,
                    response == null ? null : response.responseCode(), response == null ? null : response.responseText());
            throw new ExternalProviderException("PayDunya", "Création de la facture de collecte refusée");
        }
        return response.token();
    }

    @Override
    public boolean requestPayment(String transactionReference, String collectionToken, String payerPhoneNumber,
                                  MobileMoneyOperator operator) {
        String phone = PhoneNumberUtils.toLocalTogoNumber(payerPhoneNumber);
        PayDunyaSoftPayResponse response = switch (operator) {
            case MIXX_BY_YAS -> client.softPayTMoney(new PayDunyaTMoneyRequest(
                    properties.getCollectCustomerName(), properties.getCollectCustomerEmail(), phone, collectionToken));
            case MOOV_AFRICA-> client.softPayMoov(new PayDunyaMoovTogoRequest(
                    properties.getCollectCustomerName(), properties.getCollectCustomerEmail(),
                    properties.getCollectCustomerAddress(), phone, collectionToken));
            default -> throw new IllegalArgumentException("Opérateur non supporté pour la collecte : " + operator);
        };

        if (response == null || response.success() == null) {
            throw new ExternalProviderException("PayDunya", "Réponse de demande de paiement inexploitable");
        }
        if (!response.success()) {
            log.warn("Demande de paiement refusée pour {} : {}", transactionReference, response.message());
            return false;
        }
        return true;
    }

    @Override
    public CollectionStatusResult queryCollection(String collectionToken) {
        try {
            PayDunyaConfirmResponse response = client.confirm(collectionToken);
            if (response == null || response.status() == null || !isSuccess(response.responseCode())) {
                return CollectionStatusResult.unknown();
            }
            CollectionStatus status = switch (response.status().toLowerCase(Locale.ROOT)) {
                case "completed" -> CollectionStatus.COMPLETED;
                case "pending" -> CollectionStatus.PENDING;
                case "cancelled", "canceled", "failed" -> CollectionStatus.FAILED;
                default -> CollectionStatus.UNKNOWN;
            };
            return new CollectionStatusResult(status, parseAmount(response.invoice()), parseReference(response.customData()));
        } catch (ExternalProviderException ex) {
            log.warn("Relecture du statut de collecte impossible : {}", ex.getMessage());
            return CollectionStatusResult.unknown();
        }
    }

    private boolean isSuccess(JsonNode code) {
        return code != null && code.isTextual() && SUCCESS_CODE.equals(code.asText());
    }

    private BigDecimal parseAmount(JsonNode invoice) {
        if (invoice == null || invoice.path("total_amount").isMissingNode()) {
            return null;
        }
        try {
            return new BigDecimal(invoice.path("total_amount").asText().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String parseReference(JsonNode customData) {
        if (customData == null || customData.path("reference").isMissingNode()) {
            return null;
        }
        return customData.path("reference").asText(null);
    }
}
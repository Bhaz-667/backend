package com.kalos.backend.client.paydunya;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.client.paydunya.dto.PayDunyaDisburseStatusRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaDisburseStatusResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceResponse;
import com.kalos.backend.exception.ExternalProviderException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

/** Client bas niveau de l'API Disburse v2 de PayDunya : get-invoice, submit-invoice, check-status, check-balance. */
@Component
@Slf4j
public class PayDunyaClient {

    private final RestClient restClient;

    public PayDunyaClient(@Qualifier("payDunyaRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PayDunyaGetInvoiceResponse getInvoice(PayDunyaGetInvoiceRequest request) {
        return post("/disburse/get-invoice", request, PayDunyaGetInvoiceResponse.class, "création de l'ordre");
    }

    public PayDunyaSubmitInvoiceResponse submitInvoice(PayDunyaSubmitInvoiceRequest request) {
        return post("/disburse/submit-invoice", request, PayDunyaSubmitInvoiceResponse.class, "soumission de l'ordre");
    }

    public PayDunyaDisburseStatusResponse checkStatus(String disburseToken) {
        return post("/disburse/check-status", new PayDunyaDisburseStatusRequest(disburseToken),
                PayDunyaDisburseStatusResponse.class, "consultation du statut");
    }

    public JsonNode checkDisburseBalance() {
        try {
            JsonNode response = restClient.get()
                    .uri("/disburse/check-balance")
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw new ExternalProviderException("PayDunya", "Réponse vide lors de la consultation du solde");
            }
            return response;
        } catch (RestClientResponseException ex) {
            throw handleResponseError("consultation du solde", ex);
        } catch (RestClientException ex) {
            log.error("PayDunya consultation du solde - erreur réseau/client : {}", ex.getClass().getSimpleName());
            throw new ExternalProviderException("PayDunya", "Échec de consultation du solde", ex);
        }
    }

    private <T> T post(String uri, Object body, Class<T> type, String operation) {
        try {
            return restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(type);
        } catch (RestClientResponseException ex) {
            throw handleResponseError(operation, ex);
        } catch (RestClientException ex) {
            log.error("PayDunya {} - erreur réseau/client : {}", operation, ex.getClass().getSimpleName());
            throw new ExternalProviderException("PayDunya", "Échec de " + operation, ex);
        }
    }

    private ExternalProviderException handleResponseError(String operation, RestClientResponseException ex) {
        int status = ex.getStatusCode().value();
        String body = truncate(ex.getResponseBodyAsString());
        log.error("PayDunya {} - HTTP {} : {}", operation, status, body);
        return new ExternalProviderException(
                "PayDunya",
                "Échec de " + operation + " (HTTP " + status + ")",
                ex
        );
    }

    private String truncate(String body) {
        if (body == null || body.isBlank()) {
            return "(corps vide)";
        }
        String singleLine = body.replaceAll("\\s+", " ").trim();
        return singleLine.length() > 300 ? singleLine.substring(0, 300) + "..." : singleLine;
    }
}
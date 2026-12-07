package com.kalos.backend.client.paydunya;

import com.kalos.backend.client.paydunya.dto.PayDunyaDisburseStatusRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaDisburseStatusResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceResponse;
import com.kalos.backend.exception.ExternalProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Client bas niveau de l'API Disburse v2 de PayDunya : get-invoice, submit-invoice, check-status (tous en POST). */
@Component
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

    private <T> T post(String uri, Object body, Class<T> type, String operation) {
        try {
            return restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(type);
        } catch (RestClientException ex) {
            // Le message de l'exception ne contient ni clés ni en-têtes.
            throw new ExternalProviderException("PayDunya", "Échec de " + operation, ex);
        }
    }
}
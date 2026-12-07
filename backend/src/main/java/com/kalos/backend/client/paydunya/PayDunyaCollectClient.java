package com.kalos.backend.client.paydunya;

import com.kalos.backend.client.paydunya.dto.PayDunyaConfirmResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaCreateInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaCreateInvoiceResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaMoovTogoRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaSoftPayResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaTMoneyRequest;
import com.kalos.backend.exception.ExternalProviderException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/** Client bas niveau de l'API de collecte PayDunya (v1) : facture, SoftPay Togo, relecture du statut. */
@Component
public class PayDunyaCollectClient {

    private final RestClient restClient;

    public PayDunyaCollectClient(@Qualifier("payDunyaCollectRestClient") RestClient restClient) {
        this.restClient = restClient;
    }

    public PayDunyaCreateInvoiceResponse createInvoice(PayDunyaCreateInvoiceRequest request) {
        return post("/checkout-invoice/create", request, PayDunyaCreateInvoiceResponse.class, "création de la facture");
    }

    public PayDunyaSoftPayResponse softPayTMoney(PayDunyaTMoneyRequest request) {
        return post("/softpay/t-money-togo", request, PayDunyaSoftPayResponse.class, "demande de paiement T-Money");
    }

    public PayDunyaSoftPayResponse softPayMoov(PayDunyaMoovTogoRequest request) {
        return post("/softpay/moov-togo", request, PayDunyaSoftPayResponse.class, "demande de paiement Moov");
    }

    public PayDunyaConfirmResponse confirm(String invoiceToken) {
        try {
            return restClient.get()
                    .uri("/checkout-invoice/confirm/{token}", invoiceToken)
                    .retrieve()
                    .body(PayDunyaConfirmResponse.class);
        } catch (RestClientException ex) {
            throw new ExternalProviderException("PayDunya", "Échec de la relecture du statut de collecte", ex);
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
        } catch (RestClientException ex) {
            throw new ExternalProviderException("PayDunya", "Échec de " + operation, ex);
        }
    }
}
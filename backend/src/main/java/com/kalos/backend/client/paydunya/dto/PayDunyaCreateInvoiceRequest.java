package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/** POST /checkout-invoice/create (API v1). total_amount est un entier de FCFA. */
public record PayDunyaCreateInvoiceRequest(
        Invoice invoice,
        Store store,
        @JsonProperty("custom_data") Map<String, String> customData,
        Actions actions
) {
    public record Invoice(@JsonProperty("total_amount") long totalAmount, String description) {
    }

    public record Store(String name) {
    }

    public record Actions(@JsonProperty("callback_url") String callbackUrl) {
    }
}
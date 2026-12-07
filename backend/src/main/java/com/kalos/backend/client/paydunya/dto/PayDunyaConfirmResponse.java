package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

/** GET /checkout-invoice/confirm/{token}. invoice.total_amount peut être un nombre ou une chaîne : d'où JsonNode. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayDunyaConfirmResponse(
        @JsonProperty("response_code") JsonNode responseCode,
        String status,
        JsonNode invoice,
        @JsonProperty("custom_data") JsonNode customData
) {
}
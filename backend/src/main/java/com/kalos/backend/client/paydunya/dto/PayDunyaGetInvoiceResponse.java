package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

/** response_code est une chaîne ("00") en succès, un tableau en cas d'erreur : d'où JsonNode. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayDunyaGetInvoiceResponse(
        @JsonProperty("response_code") JsonNode responseCode,
        @JsonProperty("response_text") String responseText,
        @JsonProperty("disburse_token") String disburseToken
) {
}
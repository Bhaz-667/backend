package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayDunyaSubmitInvoiceResponse(
        @JsonProperty("response_code") JsonNode responseCode,
        @JsonProperty("response_text") String responseText,
        String status
) {
}
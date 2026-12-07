package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;

/** Statuts documentés : created, pending (intermédiaires) ; success, failed (finaux). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PayDunyaDisburseStatusResponse(
        @JsonProperty("response_code") JsonNode responseCode,
        String status,
        String token,
        @JsonProperty("disburse_id") String disburseId,
        String amount
) {
}
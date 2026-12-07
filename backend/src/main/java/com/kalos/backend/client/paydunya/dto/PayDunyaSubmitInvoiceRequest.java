package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PayDunyaSubmitInvoiceRequest(
        @JsonProperty("disburse_invoice") String disburseInvoice,
        @JsonProperty("disburse_id") String disburseId
) {
}
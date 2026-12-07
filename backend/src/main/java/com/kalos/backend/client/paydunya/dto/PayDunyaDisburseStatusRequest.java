package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PayDunyaDisburseStatusRequest(
        @JsonProperty("disburse_invoice") String disburseInvoice
) {
}
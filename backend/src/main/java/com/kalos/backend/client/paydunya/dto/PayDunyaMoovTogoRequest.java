package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PayDunyaMoovTogoRequest(
        @JsonProperty("moov_togo_customer_fullname") String fullName,
        @JsonProperty("moov_togo_email") String email,
        @JsonProperty("moov_togo_customer_address") String address,
        @JsonProperty("moov_togo_phone_number") String phone,
        @JsonProperty("payment_token") String paymentToken
) {
}
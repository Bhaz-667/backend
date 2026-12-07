package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record PayDunyaTMoneyRequest(
        @JsonProperty("name_t_money") String name,
        @JsonProperty("email_t_money") String email,
        @JsonProperty("phone_t_money") String phone,
        @JsonProperty("payment_token") String paymentToken
) {
}
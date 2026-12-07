package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** v2 : le montant est un ENTIER, le numéro est sans indicatif pays, pas de disburse_id à cette étape. */
public record PayDunyaGetInvoiceRequest(
        @JsonProperty("account_alias") String accountAlias,
        long amount,
        @JsonProperty("withdraw_mode") String withdrawMode,
        @JsonProperty("callback_url") String callbackUrl
) {
}
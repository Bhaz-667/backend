package com.kalos.backend.client.coinpayments.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CoinPaymentsAddressResult(
        String address,
        String pubkey,
        @JsonProperty("dest_tag") String destTag,
        @JsonProperty("confirms_needed") String confirmsNeeded,
        Long timeout,
        @JsonProperty("qrcode_url") String qrcodeUrl
) {
}
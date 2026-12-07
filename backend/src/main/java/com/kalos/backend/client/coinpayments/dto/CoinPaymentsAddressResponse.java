package com.kalos.backend.client.coinpayments.dto;

/** Enveloppe de réponse standard de l'API CoinPayments : {"error": "ok", "result": {...}}. */
public record CoinPaymentsAddressResponse(
        String error,
        CoinPaymentsAddressResult result
) {
}
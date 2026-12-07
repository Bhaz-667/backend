package com.kalos.backend.dto.request;

import com.kalos.backend.enums.CryptoNetworkCode;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

/** Devis Flux 2. Les bornes 100–200 000 FCFA sont contrôlées côté serveur via SystemConfig. */
public record MobileMoneyToCryptoQuoteRequest(

        @NotNull(message = "Le montant en FCFA est obligatoire")
        @Positive(message = "Le montant doit être positif")
        @Digits(integer = 9, fraction = 0, message = "Le montant doit être un nombre entier de FCFA")
        BigDecimal amountFcfa,

        @NotNull(message = "Le réseau blockchain est obligatoire")
        CryptoNetworkCode cryptoNetworkCode

) {
}
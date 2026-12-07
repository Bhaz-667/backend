package com.kalos.backend.dto.request;

import com.kalos.backend.enums.CryptoNetworkCode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Requête de simulation ("quote") appelée en temps réel pendant la saisie du montant
 * (étape 1 du flux Send Money). Ne persiste rien en base.
 */
public record TransactionQuoteRequest(

        @NotNull(message = "Le montant en FCFA est obligatoire")
        @DecimalMin(value = "100", message = "Le montant minimum autorisé est 100 FCFA")
        @DecimalMax(value = "200000", message = "Le montant maximum autorisé est 200 000 FCFA")
        @Digits(integer = 9, fraction = 0, message = "Le montant doit être un nombre entier de FCFA")
        BigDecimal amountFcfa,

        @NotNull(message = "Le réseau blockchain est obligatoire")
        CryptoNetworkCode cryptoNetworkCode

) {
}
package com.kalos.backend.dto.request;

import com.kalos.backend.enums.CryptoNetworkCode;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Initiation Flux 2. L'opérateur du payeur est déduit du préfixe de payerPhoneNumber
 * (MobileMoneyOperatorDetector). La validité de l'adresse (somme de contrôle) est vérifiée côté service.
 */
public record MobileMoneyToCryptoInitiateRequest(

        @NotNull(message = "Le montant en FCFA est obligatoire")
        @Positive(message = "Le montant doit être positif")
        @Digits(integer = 9, fraction = 0, message = "Le montant doit être un nombre entier de FCFA")
        BigDecimal amountFcfa,

        @NotNull(message = "Le réseau blockchain est obligatoire")
        CryptoNetworkCode cryptoNetworkCode,

        @NotBlank(message = "Le numéro Mobile Money payeur est obligatoire")
        @Pattern(regexp = "^\\+[1-9]\\d{6,14}$",
                message = "Le numéro doit être au format international E.164 (ex: +22890000000)")
        String payerPhoneNumber,

        @NotBlank(message = "L'adresse de réception USDT est obligatoire")
        @Size(max = 100, message = "Adresse trop longue")
        String receptionAddress

) {
}
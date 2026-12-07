package com.kalos.backend.dto.request;

import com.kalos.backend.enums.CryptoNetworkCode;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * Requête d'initiation d'une transaction. L'opérateur Mobile Money n'est plus saisi par
 * l'utilisateur : il est déduit automatiquement du préfixe de destinationPhoneNumber par
 * MobileMoneyOperatorDetector, côté TransactionServiceImpl. Le front-end n'a donc plus
 * à afficher ni transmettre ce choix.
 */
public record InitiateTransactionRequest(

        @NotNull(message = "Le montant en FCFA est obligatoire")
        @DecimalMin(value = "100", message = "Le montant minimum autorisé est 100 FCFA")
        @DecimalMax(value = "200000", message = "Le montant maximum autorisé est 200 000 FCFA")

        @Digits(integer = 9, fraction = 0, message = "Le montant doit être un nombre entier de FCFA")
        BigDecimal amountFcfa,

        @NotNull(message = "Le réseau blockchain est obligatoire")
        CryptoNetworkCode cryptoNetworkCode,

        @NotBlank(message = "Le numéro de téléphone bénéficiaire est obligatoire")
        @Pattern(
                regexp = "^\\+[1-9]\\d{6,14}$",
                message = "Le numéro doit être au format international E.164 (ex: +22890000000)"
        )
        String destinationPhoneNumber

) {
}
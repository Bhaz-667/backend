package com.kalos.backend.dto.request;

import com.kalos.backend.enums.CryptoNetworkCode;
import com.kalos.backend.enums.MobileMoneyOperator;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;

/**
 * Requête d'initiation d'une transaction (étape "Validation" du flux Send Money).
 * Crée la transaction en base, attribue une adresse de dépôt et fige le taux de change.
 *
 * L'en-tête HTTP "Idempotency-Key" est obligatoire sur l'appel correspondant (contrôlé
 * au niveau du filtre de sécurité, cf. package `security`, pas dans ce DTO).
 */
public record InitiateTransactionRequest(

        @NotNull(message = "Le montant en FCFA est obligatoire")
        @DecimalMin(value = "100", message = "Le montant minimum autorisé est 100 FCFA")
        @DecimalMax(value = "200000", message = "Le montant maximum autorisé est 200 000 FCFA")
        @Digits(integer = 15, fraction = 2, message = "Format de montant invalide")
        BigDecimal amountFcfa,

        @NotNull(message = "Le réseau blockchain est obligatoire")
        CryptoNetworkCode cryptoNetworkCode,

        @NotBlank(message = "Le numéro de téléphone bénéficiaire est obligatoire")
        @Pattern(
                regexp = "^\\+[1-9]\\d{6,14}$",
                message = "Le numéro doit être au format international E.164 (ex: +22890000000)"
        )
        String destinationPhoneNumber,

        @NotNull(message = "L'opérateur Mobile Money est obligatoire")
        MobileMoneyOperator mobileMoneyOperator

) {
}
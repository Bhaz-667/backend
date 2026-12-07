package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "kalos.coinpayments")
@Getter
@Setter
public class CoinPaymentsProperties {

    /** URL de base de l'API classique CoinPayments (endpoint unique, commande passée en paramètre "cmd"). */
    private String baseUrl;

    /** Clé publique du compte marchand KALOS (paramètre "key" de chaque requête). */
    private String publicKey;

    /** Clé privée utilisée pour signer chaque requête sortante en HMAC-SHA512. Jamais loggée. */
    private String privateKey;

    /** Secret IPN configuré côté back-office CoinPayments, utilisé pour vérifier les webhooks entrants. */
    private String ipnSecret;

    /** URL publique de notre endpoint IPN, transmise à CoinPayments lors de l'allocation d'adresse. */
    private String ipnNotificationUrl;
}
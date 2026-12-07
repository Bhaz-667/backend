package com.kalos.backend.client.coinpayments;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.client.coinpayments.dto.CoinPaymentsAddressResult;
import com.kalos.backend.config.CoinPaymentsProperties;
import com.kalos.backend.exception.CryptoWithdrawalRejectedException;
import com.kalos.backend.exception.ExternalProviderException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Client bas niveau de l'API classique CoinPayments (endpoint unique, "cmd", HMAC-SHA512 du corps brut).
 * Le corps est construit et encodé manuellement pour garantir que les octets signés sont EXACTEMENT les octets envoyés.
 */
@Component
@Slf4j
public class CoinPaymentsClient {

    private final RestClient coinPaymentsRestClient;
    private final CoinPaymentsProperties properties;
    private final ObjectMapper objectMapper;

    public CoinPaymentsClient(
            @Qualifier("coinPaymentsRestClient") RestClient coinPaymentsRestClient,
            CoinPaymentsProperties properties,
            ObjectMapper objectMapper
    ) {
        this.coinPaymentsRestClient = coinPaymentsRestClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    /** Commande "get_callback_address" : adresse de dépôt dédiée, avec IPN automatique. */
    public CoinPaymentsAddressResult getCallbackAddress(String currencyCode) {
        Map<String, String> extra = new LinkedHashMap<>();
        extra.put("currency", currencyCode);
        if (properties.getIpnNotificationUrl() != null && !properties.getIpnNotificationUrl().isBlank()) {
            extra.put("ipn_url", properties.getIpnNotificationUrl());
        }

        JsonNode root = call("get_callback_address", extra);
        String error = root.path("error").asText("");
        if (!"ok".equalsIgnoreCase(error) || root.path("result").isMissingNode()) {
            throw new ExternalProviderException("CoinPayments", "Erreur métier retournée par l'API : " + error);
        }
        try {
            return objectMapper.treeToValue(root.path("result"), CoinPaymentsAddressResult.class);
        } catch (JsonProcessingException e) {
            throw new ExternalProviderException("CoinPayments", "Réponse illisible reçue de l'API", e);
        }
    }

    /**
     * Commande "create_withdrawal". NON IDEMPOTENTE.
     *  - réponse bien formée avec error != ok => CryptoWithdrawalRejectedException (aucun retrait créé, certain)
     *  - timeout / réponse illisible          => ExternalProviderException (AMBIGU)
     * add_tx_fee=1 : les frais réseau réels sont ajoutés par CoinPayments, le destinataire reçoit exactement "amount".
     * auto_confirm=1 : pas de confirmation par e-mail.
     *
     * @return identifiant du retrait CoinPayments (distinct du hash on-chain)
     */
    public String createWithdrawal(String currencyCode, String amount, String address, String note) {
        Map<String, String> extra = new LinkedHashMap<>();
        extra.put("amount", amount);
        extra.put("currency", currencyCode);
        extra.put("address", address);
        extra.put("add_tx_fee", "1");
        extra.put("auto_confirm", "1");
        extra.put("note", note);
        if (properties.getIpnNotificationUrl() != null && !properties.getIpnNotificationUrl().isBlank()) {
            extra.put("ipn_url", properties.getIpnNotificationUrl());
        }

        JsonNode root = call("create_withdrawal", extra);
        String error = root.path("error").asText("");
        if (!"ok".equalsIgnoreCase(error)) {
            throw new CryptoWithdrawalRejectedException(error.isBlank() ? "réponse sans code d'erreur" : error);
        }
        String id = root.path("result").path("id").asText("");
        if (id.isBlank()) {
            // Réponse « ok » sans identifiant : le retrait existe peut-être. Ambigu.
            throw new ExternalProviderException("CoinPayments", "Retrait accepté mais identifiant absent de la réponse");
        }
        return id;
    }

    /** Commande "get_withdrawal_info". Retourne le noeud "result" (status, status_text, send_txid...). */
    public JsonNode getWithdrawalInfo(String withdrawalId) {
        Map<String, String> extra = new LinkedHashMap<>();
        extra.put("id", withdrawalId);

        JsonNode root = call("get_withdrawal_info", extra);
        String error = root.path("error").asText("");
        if (!"ok".equalsIgnoreCase(error) || root.path("result").isMissingNode()) {
            throw new ExternalProviderException("CoinPayments", "Lecture du retrait refusée : " + error);
        }
        return root.path("result");
    }

    /**
     * Soldes du compte, indexés par code de pièce (ex. "USDT.TRC20" -> {balance, balancef, status, coin_status}).
     * all=1 : sans lui CoinPayments omet les pièces à solde nul, et un solde nul serait indiscernable d'une pièce inconnue.
     */
    public JsonNode getBalances() {
        JsonNode root = call("balances", Map.of("all", "1"));
        if (!"ok".equalsIgnoreCase(root.path("error").asText("")) || root.path("result").isMissingNode()) {
            String reason = root.path("error").asText("réponse invalide");
            throw new ExternalProviderException("CoinPayments",
                    "balances refusé : " + (reason.length() > 100 ? reason.substring(0, 100) : reason));
        }
        return root.path("result");
    }

    /** Appel signé. Toute erreur de transport ou de lecture est AMBIGUË et lève ExternalProviderException. */
    private JsonNode call(String command, Map<String, String> extraParams) {
        Map<String, String> params = new LinkedHashMap<>();
        params.put("version", "1");
        params.put("key", properties.getPublicKey());
        params.put("format", "json");
        params.put("cmd", command);
        params.putAll(extraParams);

        String body = buildFormBody(params);
        String hmac = CoinPaymentsSignatureUtil.sign(body, properties.getPrivateKey());

        String rawResponse;
        try {
            rawResponse = coinPaymentsRestClient.post()
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .header("HMAC", hmac)
                    .body(body)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientException ex) {
            throw new ExternalProviderException("CoinPayments", "Échec de l'appel HTTP (" + command + ")", ex);
        }

        try {
            return objectMapper.readTree(rawResponse);
        } catch (JsonProcessingException | IllegalArgumentException e) {
            throw new ExternalProviderException("CoinPayments", "Réponse illisible reçue de l'API (" + command + ")", e);
        }
    }

    private String buildFormBody(Map<String, String> params) {
        return params.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8)
                        + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }
}
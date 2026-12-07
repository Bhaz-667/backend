package com.kalos.backend.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.client.coinpayments.CoinPaymentsSignatureUtil;
import com.kalos.backend.client.paydunya.PayDunyaHashUtil;
import com.kalos.backend.config.CoinPaymentsProperties;
import com.kalos.backend.config.PayDunyaProperties;
import com.kalos.backend.entity.PaymentWebhookLog;
import com.kalos.backend.enums.WebhookSource;
import com.kalos.backend.service.CryptoPayoutService;
import com.kalos.backend.service.MobileMoneyCollectionProcessingService;
import com.kalos.backend.service.PayoutExecutionService;
import com.kalos.backend.service.TransactionWebhookProcessingService;
import com.kalos.backend.service.WebhookLogService;
import com.kalos.backend.util.FormBodyParser;
import com.kalos.backend.util.HttpRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Endpoints publics appelés par CoinPayments et PayDunya. La sécurité repose sur la vérification
 * de signature (IPN) et sur la relecture authentifiée du statut (callback PayDunya).
 * La notification brute est TOUJOURS journalisée avant toute interprétation.
 */
@RestController
@RequestMapping("/api/v1/webhooks")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Webhooks", description = "Réception des notifications asynchrones CoinPayments (IPN) et PayDunya (callback)")
public class WebhookController {

    private final WebhookLogService webhookLogService;
    private final TransactionWebhookProcessingService transactionWebhookProcessingService;
    private final PayoutExecutionService payoutExecutionService;
    private final CoinPaymentsProperties coinPaymentsProperties;
    private final ObjectMapper objectMapper;

    // --- Nouveaux champs pour le Flux 2 ---
    private final MobileMoneyCollectionProcessingService collectionProcessingService;
    private final PayDunyaProperties payDunyaProperties;
    private final CryptoPayoutService cryptoPayoutService;

    /** DTO de réponse pour les webhooks JSON */
    public record WebhookResponse(String status) {}

    @PostMapping(
            value = "/coinpayments/ipn",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE,
            produces = MediaType.TEXT_PLAIN_VALUE
    )
    @Operation(
            summary = "Réceptionner une notification IPN CoinPayments",
            description = "Notification de dépôt. Le corps brut est signé en HMAC-SHA512 (header HMAC) : "
                    + "toute requête mal signée est journalisée puis rejetée sans traitement métier."
    )
    public ResponseEntity<String> receiveCoinPaymentsIpn(
            HttpServletRequest request,
            @RequestHeader(value = "HMAC", required = false) String hmacHeader
    ) throws IOException {
        String rawBody = readRawBody(request);
        String originIp = HttpRequestUtils.resolveClientIp(request);

        boolean signatureValid = CoinPaymentsSignatureUtil.verify(
                rawBody, hmacHeader, coinPaymentsProperties.getIpnSecret());

        PaymentWebhookLog logEntry = webhookLogService.recordIncomingWebhook(
                WebhookSource.COINPAYMENTS, "ipn", rawBody, serializeHeaders(request), originIp, signatureValid);

        if (!signatureValid) {
            log.warn("IPN CoinPayments rejeté : signature HMAC invalide (log {})", logEntry.getId());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("IPN Error: invalid HMAC");
        }

        Optional<String> payoutReference;
        try {
            payoutReference = transactionWebhookProcessingService.processCoinPaymentsIpn(rawBody, logEntry);
        } catch (Exception ex) {
            log.error("Échec du traitement de l'IPN CoinPayments (log {})", logEntry.getId(), ex);
            webhookLogService.markProcessingFailed(logEntry.getId(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("IPN Error: processing failed");
        }

        payoutReference.ifPresent(reference -> {
            try {
                payoutExecutionService.executePayout(reference);
            } catch (Exception ex) {
                log.error("Exécution du versement en erreur pour {} : la réconciliation prendra le relais", reference, ex);
            }
        });
        return ResponseEntity.ok("IPN OK");
    }

    @PostMapping(
            value = "/paydunya/callback",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Réceptionner un callback PayDunya",
            description = "Notification de changement de statut d'un versement. Le contenu n'est pas cru : "
                    + "il déclenche une relecture du statut via l'API check-status de PayDunya."
    )
    public ResponseEntity<WebhookResponse> receivePayDunyaCallback(HttpServletRequest request) throws IOException {
        String rawBody = readRawBody(request);
        String originIp = HttpRequestUtils.resolveClientIp(request);
        boolean structurallyValid = rawBody != null && !rawBody.isBlank();

        PaymentWebhookLog logEntry = webhookLogService.recordIncomingWebhook(
                WebhookSource.PAYDUNYA, "disburse.callback", rawBody, serializeHeaders(request), originIp, structurallyValid);

        if (!structurallyValid) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new WebhookResponse("invalid_payload"));
        }

        try {
            transactionWebhookProcessingService.processPayDunyaCallback(rawBody, logEntry);
            return ResponseEntity.ok(new WebhookResponse("received"));
        } catch (Exception ex) {
            log.error("Échec du traitement du callback PayDunya (log {})", logEntry.getId(), ex);
            webhookLogService.markProcessingFailed(logEntry.getId(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new WebhookResponse("processing_failed"));
        }
    }

    @PostMapping(
            value = "/paydunya/collect-callback",
            produces = MediaType.APPLICATION_JSON_VALUE
    )
    @Operation(
            summary = "Réceptionner un callback de collecte PayDunya (Flux 2)",
            description = "Corps form-urlencoded (data[...]). Le hash est vérifié, puis le statut réel est relu via l'API "
                    + "confirm de PayDunya avant toute décision : le contenu du callback n'est jamais cru."
    )
    public ResponseEntity<WebhookResponse> receivePayDunyaCollectCallback(HttpServletRequest request) throws IOException {
        String rawBody = readRawBody(request);
        String originIp = HttpRequestUtils.resolveClientIp(request);

        String receivedHash = FormBodyParser.parse(rawBody).get("data[hash]");
        boolean hashValid = PayDunyaHashUtil.matchesMasterKey(receivedHash, payDunyaProperties.getMasterKey());

        PaymentWebhookLog logEntry = webhookLogService.recordIncomingWebhook(
                WebhookSource.PAYDUNYA, "collect.callback", rawBody, serializeHeaders(request), originIp, hashValid);

        if (!hashValid) {
            log.warn("Callback de collecte PayDunya rejeté : hash invalide (log {})", logEntry.getId());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(new WebhookResponse("invalid_hash"));
        }

        Optional<String> payoutReference;
        try {
            payoutReference = collectionProcessingService.processCollectCallback(rawBody, logEntry);
        } catch (Exception ex) {
            log.error("Échec du traitement du callback de collecte (log {})", logEntry.getId(), ex);
            webhookLogService.markProcessingFailed(logEntry.getId(), ex.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new WebhookResponse("processing_failed"));
        }

        payoutReference.ifPresent(reference -> {
            try {
                cryptoPayoutService.executePayout(reference);
            } catch (Exception ex) {
                log.error("Exécution du retrait en erreur pour {} : la réconciliation prendra le relais", reference, ex);
            }
        });
        return ResponseEntity.ok(new WebhookResponse("received"));
    }

    private String readRawBody(HttpServletRequest request) throws IOException {
        return new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    }

    private String serializeHeaders(HttpServletRequest request) {
        Map<String, String> headers = new LinkedHashMap<>();
        Collections.list(request.getHeaderNames()).forEach(name -> headers.put(name, request.getHeader(name)));
        try {
            return objectMapper.writeValueAsString(headers);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
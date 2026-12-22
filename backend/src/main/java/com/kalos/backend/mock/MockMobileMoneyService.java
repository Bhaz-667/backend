package com.kalos.backend.mock;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.config.PayDunyaProperties;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.service.CollectionStatus;
import com.kalos.backend.service.CollectionStatusResult;
import com.kalos.backend.service.MobileMoneyCollectionService;
import com.kalos.backend.service.MobileMoneyPayoutService;
import com.kalos.backend.service.MobileMoneyPayoutStatusService;
import com.kalos.backend.service.PayoutStatus;
import com.kalos.backend.service.admin.gateway.MobileMoneyBalanceGateway;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Primary
@Profile("mock-mm")
@RequiredArgsConstructor
@Slf4j
public class MockMobileMoneyService implements
        MobileMoneyCollectionService,
        MobileMoneyPayoutService,
        MobileMoneyPayoutStatusService,
        MobileMoneyBalanceGateway {

    private final PayDunyaProperties payDunyaProperties;
    private final ObjectMapper objectMapper;

    @Value("${server.port:8080}")
    private int serverPort;

    private final RestClient webhookClient = RestClient.create();

    private final Map<String, MockCollection> collections = new ConcurrentHashMap<>();
    private final Map<String, MockPayout> payouts = new ConcurrentHashMap<>();

    public record MockCollection(
            String token,
            String reference,
            long amountFcfa,
            String payerPhoneNumber,
            MobileMoneyOperator operator,
            CollectionStatus status
    ) {}

    public record MockPayout(
            String token,
            String reference,
            long amountFcfa,
            String phoneNumber,
            MobileMoneyOperator operator,
            PayoutStatus status
    ) {}

    // ---------- Flux 2 : Collecte (Mobile Money -> Crypto) ----------

    @Override
    public String createCollection(String transactionReference, long amountFcfa, String description) {
        String token = "MOCK-COL-" + UUID.randomUUID();
        collections.put(token, new MockCollection(
                token, transactionReference, amountFcfa, null, null, CollectionStatus.PENDING));
        log.info("[MOCK-MM] Collecte créée : ref={}, montant={} FCFA, token={}",
                transactionReference, amountFcfa, token);
        return token;
    }

    @Override
    public boolean requestPayment(String transactionReference, String collectionToken,
                                  String payerPhoneNumber, MobileMoneyOperator operator) {
        collections.computeIfPresent(collectionToken, (k, old) -> new MockCollection(
                old.token(), old.reference(), old.amountFcfa(), payerPhoneNumber, operator, CollectionStatus.PENDING));
        log.info("[MOCK-MM] Push paiement simulé : ref={}, tel={}, opérateur={}, token={}",
                transactionReference, payerPhoneNumber, operator, collectionToken);
        return true;
    }

    @Override
    public CollectionStatusResult queryCollection(String collectionToken) {
        MockCollection c = collections.get(collectionToken);
        if (c == null) {
            return CollectionStatusResult.unknown();
        }
        return new CollectionStatusResult(c.status(), BigDecimal.valueOf(c.amountFcfa()), c.reference());
    }

    // ---------- Flux 1 : Versement (Crypto -> Mobile Money) ----------

    @Override
    public String createPayoutOrder(String transactionReference, long amountFcfa,
                                    String phoneNumber, MobileMoneyOperator operator) {
        String token = "MOCK-PAY-" + UUID.randomUUID();
        payouts.put(token, new MockPayout(
                token, transactionReference, amountFcfa, phoneNumber, operator, PayoutStatus.CREATED));
        log.info("[MOCK-MM] Ordre de versement créé : ref={}, montant={} FCFA, tel={}, token={}",
                transactionReference, amountFcfa, phoneNumber, token);
        return token;
    }

    @Override
    public void submitPayoutOrder(String transactionReference, String payoutToken) {
        payouts.computeIfPresent(payoutToken, (k, old) -> new MockPayout(
                old.token(), old.reference(), old.amountFcfa(), old.phoneNumber(), old.operator(), PayoutStatus.PENDING));
        log.info("[MOCK-MM] Versement soumis (en attente de confirmation mock) : ref={}, token={}",
                transactionReference, payoutToken);
    }

    @Override
    public PayoutStatus queryStatus(String transactionReference, String providerReference) {
        MockPayout p = payouts.get(providerReference);
        return p == null ? PayoutStatus.UNKNOWN : p.status();
    }

    // ---------- Monitoring admin ----------

    @Override
    public BigDecimal availableBalanceXof() {
        return new BigDecimal("5000000");
    }

    // ---------- Actions déclenchées par MockMobileMoneyController ----------

    public Map<String, Object> snapshot() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("collections", List.copyOf(collections.values()));
        out.put("payouts", List.copyOf(payouts.values()));
        return out;
    }

    public Map<String, Object> confirmCollection(String tokenOrRef, boolean success) {
        MockCollection existing = findCollection(tokenOrRef);
        CollectionStatus newStatus = success ? CollectionStatus.COMPLETED : CollectionStatus.FAILED;
        MockCollection updated = new MockCollection(
                existing.token(), existing.reference(), existing.amountFcfa(),
                existing.payerPhoneNumber(), existing.operator(), newStatus);
        collections.put(existing.token(), updated);

        String hash = sha512Hex(payDunyaProperties.getMasterKey());
        String formBody = "data[hash]=" + encode(hash)
                + "&data[invoice][token]=" + encode(existing.token());

        String url = "http://localhost:" + serverPort + "/api/v1/webhooks/paydunya/collect-callback";
        String response = webhookClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formBody)
                .retrieve()
                .body(String.class);

        log.info("[MOCK-MM] Callback collecte envoyé ({}) -> {} | statut={} | réponse={}",
                existing.reference(), url, newStatus, response);

        return Map.of(
                "reference", existing.reference(),
                "token", existing.token(),
                "mockStatus", newStatus.name(),
                "webhookResponse", response == null ? "" : response
        );
    }

    public Map<String, Object> confirmPayout(String tokenOrRef, boolean success) {
        MockPayout existing = findPayout(tokenOrRef);
        PayoutStatus newStatus = success ? PayoutStatus.SUCCEEDED : PayoutStatus.FAILED;
        MockPayout updated = new MockPayout(
                existing.token(), existing.reference(), existing.amountFcfa(),
                existing.phoneNumber(), existing.operator(), newStatus);
        payouts.put(existing.token(), updated);

        String jsonBody;
        try {
            jsonBody = objectMapper.writeValueAsString(Map.of(
                    "disburse_id", existing.reference(),
                    "token", existing.token()
            ));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Sérialisation JSON impossible", e);
        }

        String url = "http://localhost:" + serverPort + "/api/v1/webhooks/paydunya/callback";
        String response = webhookClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(jsonBody)
                .retrieve()
                .body(String.class);

        log.info("[MOCK-MM] Callback versement envoyé ({}) -> {} | statut={} | réponse={}",
                existing.reference(), url, newStatus, response);

        return Map.of(
                "reference", existing.reference(),
                "token", existing.token(),
                "mockStatus", newStatus.name(),
                "webhookResponse", response == null ? "" : response
        );
    }

    private MockCollection findCollection(String tokenOrRef) {
        MockCollection byToken = collections.get(tokenOrRef);
        if (byToken != null) {
            return byToken;
        }
        return collections.values().stream()
                .filter(c -> tokenOrRef.equals(c.reference()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Collecte introuvable : " + tokenOrRef));
    }

    private MockPayout findPayout(String tokenOrRef) {
        MockPayout byToken = payouts.get(tokenOrRef);
        if (byToken != null) {
            return byToken;
        }
        return payouts.values().stream()
                .filter(p -> tokenOrRef.equals(p.reference()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Versement introuvable : " + tokenOrRef));
    }

    private String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
    }

    private String sha512Hex(String input) {
        if (input == null || input.isBlank()) {
            throw new IllegalStateException("kalos.paydunya.master-key est vide dans application-local.yml");
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-512")
                    .digest(input.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-512 indisponible", e);
        }
    }
}
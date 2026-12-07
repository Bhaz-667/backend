package com.kalos.backend.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.dto.request.MobileMoneyToCryptoInitiateRequest;
import com.kalos.backend.dto.request.MobileMoneyToCryptoQuoteRequest;
import com.kalos.backend.dto.response.MobileMoneyToCryptoInitiationResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoQuoteResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoStatusResponse;
import com.kalos.backend.exception.IdempotencyConflictException;
import com.kalos.backend.service.IdempotenceService;
import com.kalos.backend.service.IdempotencyCheckResult;
import com.kalos.backend.service.MobileMoneyToCryptoService;
import com.kalos.backend.util.HttpRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions/mobile-money-to-crypto")
@RequiredArgsConstructor
@Validated
@Slf4j
@Tag(name = "Transactions Flux 2", description = "Achat d'USDT par Mobile Money : devis, initiation, suivi")
public class MobileMoneyToCryptoController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final MobileMoneyToCryptoService service;
    private final IdempotenceService idempotenceService;
    private final ObjectMapper objectMapper;

    @PostMapping(value = "/quote", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Devis Mobile Money vers USDT (indicatif, sans persistance)")
    public ResponseEntity<MobileMoneyToCryptoQuoteResponse> quote(@Valid @RequestBody MobileMoneyToCryptoQuoteRequest request) {
        return ResponseEntity.ok(service.computeQuote(request));
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Initier un achat d'USDT par Mobile Money",
            description = "Crée la transaction, fige le taux, crée la collecte PayDunya et pousse la demande de paiement "
                    + "sur le téléphone du payeur. Header Idempotency-Key obligatoire.",
            parameters = @Parameter(name = IDEMPOTENCY_KEY_HEADER, in = ParameterIn.HEADER, required = true,
                    description = "Clé unique par tentative (ex: UUID v4).", schema = @Schema(type = "string"))
    )
    public ResponseEntity<Object> initiate(
            @Valid @RequestBody MobileMoneyToCryptoInitiateRequest request,
            @RequestHeader(IDEMPOTENCY_KEY_HEADER) @NotBlank(message = "Le header Idempotency-Key est obligatoire") String idempotencyKey,
            HttpServletRequest httpRequest
    ) throws JsonProcessingException {

        String requestHash = idempotenceService.hashPayload(objectMapper.writeValueAsString(request));
        IdempotencyCheckResult check = idempotenceService.checkAndLock(idempotencyKey, requestHash);

        if (check instanceof IdempotencyCheckResult.Replay replay) {
            return ResponseEntity.status(replay.statusCode()).contentType(MediaType.APPLICATION_JSON).body(replay.responseBody());
        }
        if (check instanceof IdempotencyCheckResult.ConcurrentRequestInProgress) {
            throw IdempotencyConflictException.concurrentRequestInProgress();
        }
        if (check instanceof IdempotencyCheckResult.PayloadConflict) {
            throw IdempotencyConflictException.payloadConflict();
        }

        String originIp = HttpRequestUtils.resolveClientIp(httpRequest);
        String userAgent = httpRequest.getHeader(HttpHeaders.USER_AGENT);

        try {
            MobileMoneyToCryptoInitiationResponse response = service.initiate(request, originIp, userAgent);
            idempotenceService.markCompleted(idempotencyKey, HttpStatus.CREATED.value(),
                    objectMapper.writeValueAsString(response), null);
            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException ex) {
            // Compensation de l'idempotence (pas du formatage HTTP) : la clé est libérée, l'exception remonte inchangée.
            idempotenceService.markFailed(idempotencyKey);
            throw ex;
        }
    }

    @GetMapping(value = "/{reference}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Suivre une transaction Flux 2")
    public ResponseEntity<MobileMoneyToCryptoStatusResponse> status(@PathVariable String reference) {
        return ResponseEntity.ok(service.getStatusByReference(reference));
    }
}
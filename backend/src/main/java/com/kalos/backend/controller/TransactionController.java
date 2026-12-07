package com.kalos.backend.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.ApiErrorResponse;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.exception.IdempotencyConflictException;
import com.kalos.backend.service.IdempotenceService;
import com.kalos.backend.service.IdempotencyCheckResult;
import com.kalos.backend.service.TransactionService;
import com.kalos.backend.util.HttpRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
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

/**
 * Aucun bloc try/catch pour les erreurs applicatives dans ce contrôleur : toute exception
 * levée (KalosBusinessException, IdempotencyConflictException...) est interceptée et
 * uniformément formatée par GlobalExceptionHandler (Étape 9). Le seul try/catch restant
 * (markFailed) relève de la logique de compensation métier de l'idempotence, pas du
 * formatage d'erreur HTTP.
 */
@RestController
@RequestMapping("/api/v1/transactions")
@RequiredArgsConstructor
@Validated
@Slf4j
@Tag(name = "Transactions", description = "Simulation, initiation et suivi des transferts Crypto vers Mobile Money")
public class TransactionController {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final TransactionService transactionService;
    private final IdempotenceService idempotenceService;
    private final ObjectMapper objectMapper;

    @PostMapping(value = "/quote", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Calculer un devis de transaction (Quote)",
            description = "Simulation en temps réel, sans persistance, appelée pendant la saisie du montant "
                    + "(étape 1 du flux Send Money). Retourne l'équivalent USDT estimé, la commission et les frais réseau."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Devis calculé avec succès",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionQuoteResponse.class))),
            @ApiResponse(responseCode = "400", description = "Montant hors bornes ou requête invalide",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Réseau blockchain ou taux de change indisponible",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<TransactionQuoteResponse> computeQuote(
            @Valid @RequestBody TransactionQuoteRequest request
    ) {
        return ResponseEntity.ok(transactionService.computeQuote(request));
    }

    @PostMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Initier une transaction",
            description = "Crée la transaction, fige le taux de change, attribue une adresse de dépôt USDT "
                    + "et retourne l'écran « Validation » du flux Send Money. Nécessite un header Idempotency-Key "
                    + "unique par tentative : toute requête rejouée avec la même clé et le même contenu reçoit "
                    + "la réponse originale sans recréer de transaction.",
            parameters = {
                    @Parameter(
                            name = IDEMPOTENCY_KEY_HEADER,
                            in = ParameterIn.HEADER,
                            required = true,
                            description = "Clé unique générée côté client mobile pour cette tentative d'initiation (ex: UUID v4).",
                            schema = @Schema(type = "string")
                    )
            }
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Transaction initiée avec succès",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionInitiationResponse.class))),
            @ApiResponse(responseCode = "200", description = "Requête déjà traitée précédemment : réponse originale rejouée à l'identique",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionInitiationResponse.class))),
            @ApiResponse(responseCode = "400", description = "Requête invalide (validation Jakarta, ou header Idempotency-Key manquant)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "403", description = "Numéro Mobile Money ou adresse IP d'origine bloqués (anti-fraude)",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "409", description = "Conflit d'idempotence : requête concurrente en cours, ou clé réutilisée avec un contenu différent",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class))),
            @ApiResponse(responseCode = "503", description = "Réseau blockchain ou taux de change indisponible",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<Object> initiateTransaction(
            @Valid @RequestBody InitiateTransactionRequest request,
            @RequestHeader(IDEMPOTENCY_KEY_HEADER) @NotBlank(message = "Le header Idempotency-Key est obligatoire") String idempotencyKey,
            HttpServletRequest httpRequest
    ) throws JsonProcessingException {

        String requestPayloadJson = objectMapper.writeValueAsString(request);
        String requestHash = idempotenceService.hashPayload(requestPayloadJson);

        IdempotencyCheckResult checkResult = idempotenceService.checkAndLock(idempotencyKey, requestHash);

        if (checkResult instanceof IdempotencyCheckResult.Replay replay) {
            log.info("Idempotence : requête rejouée pour la clé {}", idempotencyKey);
            return ResponseEntity.status(replay.statusCode())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(replay.responseBody());
        }

        if (checkResult instanceof IdempotencyCheckResult.ConcurrentRequestInProgress) {
            throw IdempotencyConflictException.concurrentRequestInProgress();
        }

        if (checkResult instanceof IdempotencyCheckResult.PayloadConflict) {
            throw IdempotencyConflictException.payloadConflict();
        }

        // IdempotencyCheckResult.Proceed : le verrou IN_PROGRESS est posé, on peut traiter.
        String originIp = HttpRequestUtils.resolveClientIp(httpRequest);
        String userAgent = httpRequest.getHeader(HttpHeaders.USER_AGENT);

        try {
            TransactionInitiationResponse response = transactionService.initiateTransaction(request, originIp, userAgent);
            String responseJson = objectMapper.writeValueAsString(response);

            idempotenceService.markCompleted(idempotencyKey, HttpStatus.CREATED.value(), responseJson, null);

            return ResponseEntity.status(HttpStatus.CREATED).body(response);
        } catch (RuntimeException ex) {
            // Compensation métier de l'idempotence (pas du formatage HTTP) : la clé est
            // libérée pour permettre une nouvelle tentative légitime, puis l'exception
            // d'origine remonte inchangée vers GlobalExceptionHandler.
            idempotenceService.markFailed(idempotencyKey);
            throw ex;
        }
    }

    @GetMapping(value = "/{reference}", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Consulter le statut d'une transaction",
            description = "Utilisé par l'application mobile pour le polling de l'avancement (PENDING -> ... -> "
                    + "COMPLETED/FAILED/EXPIRED) via la référence lisible communiquée à l'initiation."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Statut de la transaction",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = TransactionStatusResponse.class))),
            @ApiResponse(responseCode = "404", description = "Aucune transaction trouvée pour cette référence",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiErrorResponse.class)))
    })
    public ResponseEntity<TransactionStatusResponse> getStatus(
            @Parameter(description = "Référence lisible de la transaction", example = "KAL-7XJ9K2QM")
            @PathVariable String reference
    ) {
        return ResponseEntity.ok(transactionService.getStatusByReference(reference));
    }
}
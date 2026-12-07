package com.kalos.backend.controller;

import com.kalos.backend.dto.response.CryptoNetworkResponse;
import com.kalos.backend.dto.response.ExchangeRateResponse;
import com.kalos.backend.service.ReferenceDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Expose les données de référence nécessaires aux écrans "Choix réseau" et à l'affichage
 * du taux indicatif en page d'accueil. Endpoints publics, sans authentification (account-less),
 * en lecture seule.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Données de référence", description = "Réseaux blockchain disponibles et taux de change en vigueur")
public class ReferenceDataController {

    private final ReferenceDataService referenceDataService;

    @GetMapping(value = "/networks", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Lister les réseaux blockchain actifs",
            description = "Retourne les réseaux USDT-TRC20 / USDT-BEP20 actuellement activés, avec leurs frais "
                    + "estimés et bornes de dépôt, pour l'étape « Choix réseau » du flux Send Money."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Liste des réseaux actifs",
                    content = @Content(mediaType = "application/json",
                            array = @io.swagger.v3.oas.annotations.media.ArraySchema(schema = @Schema(implementation = CryptoNetworkResponse.class))))
    })
    public ResponseEntity<List<CryptoNetworkResponse>> listActiveNetworks() {
        return ResponseEntity.ok(referenceDataService.listActiveNetworks());
    }

    @GetMapping(value = "/exchange-rates/current", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(
            summary = "Récupérer le taux de change actif",
            description = "Retourne le taux de change actuellement en vigueur pour une paire de devises "
                    + "(par défaut USDT/XOF, ex: 1 USDT ≈ 610 FCFA), utilisé pour l'affichage indicatif."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Taux de change actif trouvé",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ExchangeRateResponse.class))),
            @ApiResponse(responseCode = "503", description = "Aucun taux actif disponible pour cette paire de devises",
                    content = @Content(mediaType = "application/json"))
    })
    public ResponseEntity<ExchangeRateResponse> getCurrentExchangeRate(
            @Parameter(description = "Devise de base", example = "USDT")
            @RequestParam(name = "base", defaultValue = "USDT") String baseCurrency,
            @Parameter(description = "Devise cible", example = "XOF")
            @RequestParam(name = "quote", defaultValue = "XOF") String quoteCurrency
    ) {
        return ResponseEntity.ok(referenceDataService.getCurrentExchangeRate(baseCurrency, quoteCurrency));
    }
}
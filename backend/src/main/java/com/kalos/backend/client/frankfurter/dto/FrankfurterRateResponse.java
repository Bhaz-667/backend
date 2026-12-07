package com.kalos.backend.client.frankfurter.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Réponse de GET /v2/rate/{base}/{quote}, objet plat vérifié :
 * {"date":"2026-10-22","base":"USD","quote":"XOF","rate":583.67}.
 * rate est un BigDecimal : Jackson le lit depuis le texte JSON, sans passer par un double.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record FrankfurterRateResponse(
        LocalDate date,
        String base,
        String quote,
        BigDecimal rate
) {
}
package com.kalos.backend.service;

import com.kalos.backend.exception.TransactionAmountOutOfRangeException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * Bornes de montant lues dans SystemConfig, appliquées au montant BRUT saisi. Utilisé par le Flux 2 ;
 * le Flux 1 porte encore sa propre copie privée (nettoyage possible plus tard, sans urgence).
 */
@Component
@RequiredArgsConstructor
public class TransactionAmountBoundsValidator {

    private final SystemConfigService systemConfigService;

    public void assertWithinBounds(BigDecimal amountFcfa) {
        BigDecimal min = systemConfigService.getMinTransactionAmountFcfa();
        BigDecimal max = systemConfigService.getMaxTransactionAmountFcfa();
        if (amountFcfa.compareTo(min) < 0 || amountFcfa.compareTo(max) > 0) {
            throw new TransactionAmountOutOfRangeException(amountFcfa, min, max);
        }
    }
}
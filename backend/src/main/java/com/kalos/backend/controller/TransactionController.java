package com.kalos.backend.controller;

import com.kalos.backend.dto.request.InitiateTransactionRequest;
import com.kalos.backend.dto.request.TransactionQuoteRequest;
import com.kalos.backend.dto.response.TransactionInitiationResponse;
import com.kalos.backend.dto.response.TransactionQuoteResponse;
import com.kalos.backend.dto.response.TransactionStatusResponse;
import com.kalos.backend.service.TransactionService;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    /** 1. Simulation / Devis en temps réel */
    @PostMapping("/quote")
    public ResponseEntity<TransactionQuoteResponse> computeQuote(@Valid @RequestBody TransactionQuoteRequest request) {
        TransactionQuoteResponse response = transactionService.computeQuote(request);
        return ResponseEntity.ok(response);
    }

    /** 2. Initiation de la transaction */
    @PostMapping
    public ResponseEntity<TransactionInitiationResponse> initiate(
            @Valid @RequestBody InitiateTransactionRequest request,
            @RequestHeader(value = "X-Forwarded-For", defaultValue = "127.0.0.1") String originIpAddress,
            @RequestHeader(value = "User-Agent", defaultValue = "Unknown") String userAgent
    ) {
        TransactionInitiationResponse response = transactionService.initiateTransaction(request, originIpAddress, userAgent);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /** 3. Consultation du statut par référence (pour le polling mobile) */
    @GetMapping("/status/{reference}")
    public ResponseEntity<TransactionStatusResponse> getStatus(@PathVariable String reference) {
        TransactionStatusResponse response = transactionService.getStatusByReference(reference);
        return ResponseEntity.ok(response);
    }
}
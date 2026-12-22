package com.kalos.backend.mock;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/mock/mobile-money")
@Profile("mock-mm")
@RequiredArgsConstructor
public class MockMobileMoneyController {

    private final MockMobileMoneyService mockService;

    @GetMapping("/state")
    public Map<String, Object> state() {
        return mockService.snapshot();
    }

    @PostMapping("/collections/{tokenOrRef}/confirm")
    public Map<String, Object> confirmCollection(
            @PathVariable String tokenOrRef,
            @RequestParam(defaultValue = "true") boolean success
    ) {
        return mockService.confirmCollection(tokenOrRef, success);
    }

    @PostMapping("/payouts/{tokenOrRef}/confirm")
    public Map<String, Object> confirmPayout(
            @PathVariable String tokenOrRef,
            @RequestParam(defaultValue = "true") boolean success
    ) {
        return mockService.confirmPayout(tokenOrRef, success);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> handleNotFound(IllegalArgumentException ex) {
        String message = ex.getMessage() != null ? ex.getMessage() : "Ressource introuvable";
        return Map.of("error", message);
    }
}
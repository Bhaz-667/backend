package com.kalos.backend.client.paydunya.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record PayDunyaSoftPayResponse(Boolean success, String message) {
}
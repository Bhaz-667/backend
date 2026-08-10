package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class CryptoNetworkUnavailableException extends KalosBusinessException {

    public CryptoNetworkUnavailableException(String networkCode) {
        super("Le réseau blockchain " + networkCode + " est introuvable ou temporairement désactivé",
                HttpStatus.SERVICE_UNAVAILABLE);
    }
}
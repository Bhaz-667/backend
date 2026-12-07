package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

public class InvalidReceptionAddressException extends KalosBusinessException {

    public InvalidReceptionAddressException(String networkName) {
        super("INVALID_RECEPTION_ADDRESS",
                "L'adresse de réception n'est pas une adresse valide pour le réseau " + networkName
                        + ". Vérifiez-la : une adresse erronée entraîne une perte définitive des fonds.",
                HttpStatus.BAD_REQUEST);
    }
}
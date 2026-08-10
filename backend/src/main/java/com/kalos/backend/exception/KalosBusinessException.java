package com.kalos.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Racine commune de toutes les exceptions métier KALOS. Porte le statut HTTP cible,
 * afin que la couche service reste totalement indépendante de la couche web :
 * c'est le futur handler global (Étape 9) qui lira ce statut, jamais le service lui-même.
 */
public abstract class KalosBusinessException extends RuntimeException {

    private final HttpStatus httpStatus;

    protected KalosBusinessException(String message, HttpStatus httpStatus) {
        super(message);
        this.httpStatus = httpStatus;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }
}
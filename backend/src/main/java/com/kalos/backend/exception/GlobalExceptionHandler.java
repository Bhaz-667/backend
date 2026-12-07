package com.kalos.backend.exception;

import com.kalos.backend.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.List;

/**
 * Point de convergence UNIQUE de toutes les erreurs de l'API KALOS.
 * Gère l'ensemble des exceptions de manière centralisée pour garantir un format
 * de réponse homogène (ApiErrorResponse).
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    // =====================================================================
    // 1. Exceptions métier KALOS
    // =====================================================================

    @ExceptionHandler(KalosBusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleKalosBusinessException(
            KalosBusinessException ex, HttpServletRequest request
    ) {
        log.warn("Exception métier [{}] sur {} {} : {}",
                ex.getErrorCode(), request.getMethod(), request.getRequestURI(), ex.getMessage());

        return buildResponse(ex.getHttpStatus(), ex.getErrorCode(), ex.getMessage(), request.getRequestURI(), List.of());
    }

    // =====================================================================
    // 2. Erreurs de validation Jakarta Validation (@Valid sur @RequestBody)
    // =====================================================================

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request
    ) {
        String path = request.getRequestURI();

        List<ApiErrorResponse.FieldError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::toFieldError)
                .toList();

        log.warn("Erreur de validation sur {} : {} champ(s) invalide(s)", path, fieldErrors.size());

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "VALIDATION_ERROR",
                "La requête contient un ou plusieurs champs invalides.",
                path,
                fieldErrors
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request
    ) {
        List<ApiErrorResponse.FieldError> fieldErrors = ex.getConstraintViolations().stream()
                .map(violation -> new ApiErrorResponse.FieldError(
                        violation.getPropertyPath().toString(),
                        violation.getInvalidValue() != null ? violation.getInvalidValue().toString() : null,
                        violation.getMessage()
                ))
                .toList();

        log.warn("Violation de contrainte sur {} : {}", request.getRequestURI(), ex.getMessage());

        return buildResponse(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR",
                "La requête contient un ou plusieurs paramètres invalides.", request.getRequestURI(), fieldErrors);
    }

    // =====================================================================
    // 3. En-têtes, paramètres et corps de requête malformés
    // =====================================================================

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingRequestHeader(
            MissingRequestHeaderException ex, HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        log.warn("Header obligatoire manquant sur {} : {}", path, ex.getHeaderName());

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "MISSING_HEADER",
                "Le header obligatoire '" + ex.getHeaderName() + "' est manquant.",
                path,
                List.of()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ApiErrorResponse> handleMissingServletRequestParameter(
            MissingServletRequestParameterException ex, HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        log.warn("Paramètre obligatoire manquant sur {} : {}", path, ex.getParameterName());

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "MISSING_PARAMETER",
                "Le paramètre obligatoire '" + ex.getParameterName() + "' est manquant.",
                path,
                List.of()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        log.warn("Corps de requête JSON illisible ou malformé sur {} : {}", path, ex.getMessage());

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "MALFORMED_REQUEST_BODY",
                "Le corps de la requête est illisible ou mal formé (JSON invalide ou type de champ incorrect).",
                path,
                List.of()
        );
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorResponse> handleHttpRequestMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, HttpServletRequest request
    ) {
        String path = request.getRequestURI();
        log.warn("Méthode HTTP non supportée sur {} : {}", path, ex.getMethod());

        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.METHOD_NOT_ALLOWED.value(),
                HttpStatus.METHOD_NOT_ALLOWED.getReasonPhrase(),
                "METHOD_NOT_ALLOWED",
                "La méthode HTTP '" + ex.getMethod() + "' n'est pas supportée pour cette ressource.",
                path,
                List.of()
        );
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(body);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request
    ) {
        log.warn("Type invalide pour le paramètre '{}' sur {} : {}",
                ex.getName(), request.getRequestURI(), ex.getMessage());

        String message = String.format("La valeur fournie pour le paramètre '%s' est invalide.", ex.getName());
        return buildResponse(HttpStatus.BAD_REQUEST, "TYPE_MISMATCH", message, request.getRequestURI(), List.of());
    }

    // =====================================================================
    // 4. Intégrité des données (contraintes UNIQUE / CHECK PostgreSQL)
    // =====================================================================

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrityViolation(
            DataIntegrityViolationException ex, HttpServletRequest request
    ) {
        log.warn("Violation d'intégrité des données sur {} {} : {}",
                request.getMethod(), request.getRequestURI(), ex.getMostSpecificCause().getMessage());

        return buildResponse(HttpStatus.CONFLICT, "DATA_INTEGRITY_VIOLATION",
                "L'opération entre en conflit avec une contrainte d'intégrité existante.",
                request.getRequestURI(), List.of());
    }

    // =====================================================================
    // 5. Filet de sécurité générique
    // =====================================================================

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnexpectedException(
            Exception ex, HttpServletRequest request
    ) {
        log.error("Erreur technique inattendue sur {} {}", request.getMethod(), request.getRequestURI(), ex);

        return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Une erreur technique inattendue est survenue. Veuillez réessayer ultérieurement ou contacter le support.",
                request.getRequestURI(), List.of());
    }

    // =====================================================================
    // Helpers privés
    // =====================================================================

    private ResponseEntity<ApiErrorResponse> buildResponse(
            HttpStatus status, String errorCode, String message, String path, List<ApiErrorResponse.FieldError> fieldErrors
    ) {
        ApiErrorResponse body = new ApiErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), errorCode, message, path, fieldErrors
        );
        return ResponseEntity.status(status).body(body);
    }

    private ApiErrorResponse.FieldError toFieldError(FieldError fieldError) {
        return new ApiErrorResponse.FieldError(
                fieldError.getField(),
                fieldError.getRejectedValue() != null ? fieldError.getRejectedValue().toString() : null,
                fieldError.getDefaultMessage()
        );
    }
}
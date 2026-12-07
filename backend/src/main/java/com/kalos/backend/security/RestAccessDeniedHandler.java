package com.kalos.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.dto.response.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

/**
 * SecurityConfig (Étape 7) applique anyRequest().denyAll() par défaut : sans ce handler,
 * un tel refus produit la page d'erreur HTML brute de Tomcat plutôt qu'un ApiErrorResponse
 * JSON cohérent avec le reste de l'API. Ce composant s'exécute AVANT le DispatcherServlet
 * (dans la chaîne de filtres Spring Security) : il ne peut donc pas passer par
 * GlobalExceptionHandler, d'où cette construction manuelle, volontairement alignée sur le
 * même contrat ApiErrorResponse.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    @Override
    public void handle(
            HttpServletRequest request,
            HttpServletResponse response,
            AccessDeniedException accessDeniedException
    ) throws IOException {
        log.warn("Accès refusé par la politique de sécurité sur {} {}", request.getMethod(), request.getRequestURI());

        ApiErrorResponse error = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.FORBIDDEN.value(),
                HttpStatus.FORBIDDEN.getReasonPhrase(),
                "ACCESS_DENIED",
                "L'accès à cette ressource n'est pas autorisé.",
                request.getRequestURI(),
                List.of()
        );

        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
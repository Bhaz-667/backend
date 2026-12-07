package com.kalos.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.config.IdempotencyEnforcementProperties;
import com.kalos.backend.dto.response.ApiErrorResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Component
@RequiredArgsConstructor
@Slf4j
public class IdempotencyKeyEnforcementFilter extends OncePerRequestFilter {

    private static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";
    private static final Set<HttpMethod> MUTATIVE_METHODS = Set.of(HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH);

    private final IdempotencyEnforcementProperties properties;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String path = request.getRequestURI();
        HttpMethod method = HttpMethod.valueOf(request.getMethod());

        boolean requiresIdempotencyKey = MUTATIVE_METHODS.contains(method)
                && properties.getProtectedPaths().contains(path);

        if (requiresIdempotencyKey) {
            String headerValue = request.getHeader(IDEMPOTENCY_KEY_HEADER);
            if (headerValue == null || headerValue.isBlank()) {
                log.warn("Requête {} {} rejetée : header {} manquant", method, path, IDEMPOTENCY_KEY_HEADER);
                writeMissingHeaderError(response, path);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private void writeMissingHeaderError(HttpServletResponse response, String path) throws IOException {
        ApiErrorResponse error = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                HttpStatus.BAD_REQUEST.getReasonPhrase(),
                "MISSING_HEADER",
                "Le header " + IDEMPOTENCY_KEY_HEADER + " est obligatoire pour cette opération.",
                path,
                List.of()
        );
        response.setStatus(HttpStatus.BAD_REQUEST.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
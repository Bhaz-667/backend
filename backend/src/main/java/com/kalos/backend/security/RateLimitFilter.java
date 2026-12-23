package com.kalos.backend.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.dto.response.ApiErrorResponse;
import com.kalos.backend.util.HttpRequestUtils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.cors.CorsUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String ADMIN_PATH_PREFIX = "/api/v1/admin/";
    private static final String WEBHOOK_PATH_PREFIX = "/api/v1/webhooks/";
    private static final String API_PATH_PREFIX = "/api/v1/";

    private static final List<String> ADMIN_CREDENTIAL_PATHS = List.of(
            "/api/v1/admin/auth/login",
            "/api/v1/admin/auth/refresh",
            "/api/v1/admin/auth/totp/"
    );

    private final RateLimiterService rateLimiterService;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        if (CorsUtils.isPreFlightRequest(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();

        RateLimitPolicyType policyType = resolvePolicy(path);
        if (policyType == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientIp = HttpRequestUtils.resolveClientIp(request);
        boolean allowed = rateLimiterService.tryConsume(policyType, clientIp);

        if (!allowed) {
            log.warn("Rate limit dépassé ({}) pour l'IP {} sur {}", policyType, clientIp, path);
            writeTooManyRequests(response, path);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private RateLimitPolicyType resolvePolicy(String path) {
        if (path.startsWith(ADMIN_PATH_PREFIX)) {
            return ADMIN_CREDENTIAL_PATHS.stream().anyMatch(path::startsWith)
                    ? RateLimitPolicyType.ADMIN_AUTH
                    : RateLimitPolicyType.ADMIN;
        }
        if (path.startsWith(WEBHOOK_PATH_PREFIX)) {
            return RateLimitPolicyType.WEBHOOK;
        }
        if (path.startsWith(API_PATH_PREFIX)) {
            return RateLimitPolicyType.MOBILE_PUBLIC;
        }
        return null;
    }

    private void writeTooManyRequests(HttpServletResponse response, String path) throws IOException {
        ApiErrorResponse error = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.TOO_MANY_REQUESTS.value(),
                HttpStatus.TOO_MANY_REQUESTS.getReasonPhrase(),
                "RATE_LIMIT_EXCEEDED",
                "Trop de requêtes envoyées dans un court intervalle. Veuillez réessayer dans quelques instants.",
                path,
                List.of()
        );
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Retry-After", "60");
        response.getWriter().write(objectMapper.writeValueAsString(error));
    }
}
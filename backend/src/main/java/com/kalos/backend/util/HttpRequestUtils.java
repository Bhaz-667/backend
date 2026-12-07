package com.kalos.backend.util;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Résolution de l'adresse IP réelle du client derrière un reverse proxy / load balancer
 * (Nginx, API Gateway...). Priorité aux en-têtes de proxy standards avant repli sur
 * l'adresse socket directe.
 */
public final class HttpRequestUtils {

    private static final String[] PROXY_IP_HEADERS = {"X-Forwarded-For", "X-Real-IP"};

    private HttpRequestUtils() {
    }

    public static String resolveClientIp(HttpServletRequest request) {
        for (String header : PROXY_IP_HEADERS) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank() && !"unknown".equalsIgnoreCase(value)) {
                // X-Forwarded-For peut contenir une chaîne "client, proxy1, proxy2" : le premier maillon est le client réel.
                return value.split(",")[0].trim();
            }
        }
        return request.getRemoteAddr();
    }
}
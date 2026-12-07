package com.kalos.backend.security.admin;

import com.kalos.backend.util.HttpRequestUtils;
import jakarta.servlet.http.HttpServletRequest;

/** Provenance de la requête, enregistrée avec chaque action d'audit. */
public record AdminRequestContext(String ipAddress, String userAgent) {

    public static AdminRequestContext from(HttpServletRequest request) {
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > 255) {
            userAgent = userAgent.substring(0, 255);
        }
        return new AdminRequestContext(HttpRequestUtils.resolveClientIp(request), userAgent);
    }
}
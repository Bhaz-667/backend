package com.kalos.backend.security.admin;

import jakarta.servlet.http.HttpServletRequest;

import java.util.UUID;
import java.util.regex.Pattern;

/** Acteur, provenance et identifiant de corrélation d'une commande. */
public record AdminCommandContext(AdminPrincipal actor, AdminRequestContext request, String correlationId) {

    private static final Pattern VALID_ID = Pattern.compile("^[A-Za-z0-9_.\\-]{8,64}$");

    public static AdminCommandContext from(AdminPrincipal actor, HttpServletRequest http) {
        String header = http.getHeader("X-Correlation-Id");
        String id = header != null && VALID_ID.matcher(header).matches() ? header : UUID.randomUUID().toString();
        return new AdminCommandContext(actor, AdminRequestContext.from(http), id);
    }
}
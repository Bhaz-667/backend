package com.kalos.backend.security.admin;

import com.kalos.backend.dto.response.ApiErrorResponse;
import com.kalos.backend.enums.AuditActionType;
import com.kalos.backend.enums.AuditOutcome;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

/** Refus d'autorisation levé par @PreAuthorize : 403 JSON cohérent, et trace d'audit DENIED indépendante. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
@RequiredArgsConstructor
@Slf4j
public class AdminAccessDeniedAdvice {

    private static final String ADMIN_PREFIX = "/api/v1/admin/";

    private final AdminAuditService auditService;

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handle(AccessDeniedException ex, HttpServletRequest request) {
        String path = request.getRequestURI();
        log.warn("Accès refusé sur {} {}", request.getMethod(), path);
        auditDenied(request);

        ApiErrorResponse body = new ApiErrorResponse(Instant.now(), HttpStatus.FORBIDDEN.value(),
                HttpStatus.FORBIDDEN.getReasonPhrase(), "ACCESS_DENIED",
                "L'accès à cette ressource n'est pas autorisé.", path, List.of());
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
    }

    private void auditDenied(HttpServletRequest request) {
        if (!request.getRequestURI().startsWith(ADMIN_PREFIX)) {
            return;
        }
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            AdminPrincipal actor = auth != null && auth.getPrincipal() instanceof AdminPrincipal p ? p : null;
            auditService.recordIndependent(AuditEntry.of(actor, AuditActionType.ACCESS_DENIED, AuditOutcome.DENIED,
                    "ENDPOINT", request.getMethod() + " " + request.getRequestURI(), null, null,
                    "Rôle insuffisant", AdminRequestContext.from(request)));
        } catch (RuntimeException e) {
            // Une défaillance d'audit ne doit jamais changer la réponse au client.
            log.error("Échec de l'audit d'un accès refusé", e);
        }
    }
}
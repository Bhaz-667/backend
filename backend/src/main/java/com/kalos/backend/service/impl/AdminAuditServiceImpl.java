package com.kalos.backend.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.kalos.backend.entity.AdminAuditLog;
import com.kalos.backend.repository.AdminAuditLogRepository;
import com.kalos.backend.service.AdminAuditService;
import com.kalos.backend.service.AuditEntry;
import com.kalos.backend.service.AuditSearchCriteria;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminAuditServiceImpl implements AdminAuditService {

    private static final int MAX_JSON_LENGTH = 20_000;

    private final AdminAuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public AdminAuditLog record(AuditEntry entry) {
        return persist(entry);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public AdminAuditLog recordIndependent(AuditEntry entry) {
        return persist(entry);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<AdminAuditLog> search(AuditSearchCriteria c, Pageable pageable) {
        Specification<AdminAuditLog> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (c.adminId() != null) {
                predicates.add(cb.equal(root.get("adminId"), c.adminId()));
            }
            if (c.actionType() != null) {
                predicates.add(cb.equal(root.get("actionType"), c.actionType()));
            }
            if (c.outcome() != null) {
                predicates.add(cb.equal(root.get("outcome"), c.outcome()));
            }
            if (c.targetEntity() != null && !c.targetEntity().isBlank()) {
                predicates.add(cb.equal(root.get("targetEntity"), c.targetEntity()));
            }
            if (c.targetEntityId() != null && !c.targetEntityId().isBlank()) {
                predicates.add(cb.equal(root.get("targetEntityId"), c.targetEntityId()));
            }
            if (c.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), c.from()));
            }
            if (c.to() != null) {
                predicates.add(cb.lessThan(root.get("createdAt"), c.to()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return auditLogRepository.findAll(spec, pageable);
    }

    private AdminAuditLog persist(AuditEntry e) {
        AdminAuditLog saved = auditLogRepository.save(AdminAuditLog.builder()
                .adminId(e.adminId())
                .adminEmail(e.adminEmail())
                .actionType(e.actionType())
                .outcome(e.outcome())
                .targetEntity(e.targetEntity())
                .targetEntityId(e.targetEntityId())
                .oldValueJson(toJson(e.oldValue()))
                .newValueJson(toJson(e.newValue()))
                .reason(truncate(e.reason(), 500))
                .ipAddress(e.context() == null ? null : e.context().ipAddress())
                .userAgent(e.context() == null ? null : e.context().userAgent())
                .createdAt(Instant.now(clock))
                .build());
        log.info("AUDIT {} {} par {} sur {}:{}", e.actionType(), e.outcome(), e.adminEmail(), e.targetEntity(), e.targetEntityId());
        return saved;
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return truncate(objectMapper.writeValueAsString(value), MAX_JSON_LENGTH);
        } catch (JsonProcessingException ex) {
            // La trace ne doit jamais faire échouer l'action ; on le signale dans la trace elle-même.
            log.warn("Valeur d'audit non sérialisable : {}", value.getClass().getSimpleName());
            return "\"<non sérialisable>\"";
        }
    }

    private String truncate(String text, int max) {
        return text != null && text.length() > max ? text.substring(0, max) : text;
    }
}
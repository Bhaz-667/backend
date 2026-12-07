package com.kalos.backend.repository;

import com.kalos.backend.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.repository.Repository;

import java.util.Optional;
import java.util.UUID;

/** Append-only : uniquement écriture d'une nouvelle entrée et lecture. */
public interface AdminAuditLogRepository extends Repository<AdminAuditLog, UUID> {

    AdminAuditLog save(AdminAuditLog entry);

    Optional<AdminAuditLog> findById(UUID id);

    Page<AdminAuditLog> findAll(Specification<AdminAuditLog> specification, Pageable pageable);
}
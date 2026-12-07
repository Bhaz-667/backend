package com.kalos.backend.service;

import com.kalos.backend.entity.AdminAuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface AdminAuditService {

    /**
     * Trace une action DANS la transaction de l'appelant (propagation MANDATORY) : l'action et sa trace sont
     * validées ou annulées ensemble. Appeler hors transaction est une erreur de programmation et échoue.
     */
    AdminAuditLog record(AuditEntry entry);

    /**
     * Trace dans une transaction indépendante (REQUIRES_NEW) : pour les tentatives refusées ou en échec, et les
     * événements d'authentification, qui ne doivent jamais disparaître avec un rollback.
     */
    AdminAuditLog recordIndependent(AuditEntry entry);

    Page<AdminAuditLog> search(AuditSearchCriteria criteria, Pageable pageable);
}
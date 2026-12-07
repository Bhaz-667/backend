package com.kalos.backend.repository;

import com.kalos.backend.entity.ExchangeRateFetchLog;
import com.kalos.backend.enums.ExchangeRateFetchStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface ExchangeRateFetchLogRepository extends JpaRepository<ExchangeRateFetchLog, UUID> {

    /** Dernière tentative d'un statut donné (ex: dernier SUCCESS), utile au futur écran d'administration (Phase F). */
    Optional<ExchangeRateFetchLog> findFirstByStatusOrderByAttemptedAtDesc(ExchangeRateFetchStatus status);
}
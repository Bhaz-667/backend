package com.kalos.backend.repository;

import com.kalos.backend.entity.BlacklistedAddress;
import com.kalos.backend.enums.BlacklistEntityType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BlacklistedAddressRepository extends JpaRepository<BlacklistedAddress, UUID> {

    Optional<BlacklistedAddress> findByEntityTypeAndValue(BlacklistEntityType entityType, String value);

    /** Contrôle anti-fraude appelé avant chaque création de transaction (adresse, téléphone, IP). */
    boolean existsByEntityTypeAndValueAndIsActiveTrue(BlacklistEntityType entityType, String value);

    /** Utilisé par le job de nettoyage des blocages temporaires arrivés à expiration. */
    List<BlacklistedAddress> findByIsActiveTrueAndExpiresAtBefore(Instant threshold);
}
package com.kalos.backend.repository;

import com.kalos.backend.entity.IdempotencyKey;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, UUID> {

    Optional<IdempotencyKey> findByKeyValue(String keyValue);

    /**
     * Verrou pessimiste : nécessaire pour l'opération atomique "vérifier puis créer/mettre à jour"
     * lorsque deux requêtes strictement concurrentes arrivent avec la même clé d'idempotence.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select k from IdempotencyKey k where k.keyValue = :keyValue")
    Optional<IdempotencyKey> findByKeyValueForUpdate(@Param("keyValue") String keyValue);

    /** Purge périodique des clés expirées (job planifié). */
    @Modifying
    @Query("delete from IdempotencyKey k where k.expiresAt < :threshold")
    int deleteAllExpired(@Param("threshold") Instant threshold);
}
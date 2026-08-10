package com.kalos.backend.repository;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID> {

    /** Recherche par référence lisible communiquée à l'utilisateur (ex: KAL-7X9K2M). */
    Optional<Transaction> findByReference(String reference);

    boolean existsByReference(String reference);

    /** Utilisé par le scanner blockchain pour retrouver la transaction correspondant à une adresse surveillée. */
    Optional<Transaction> findByDepositAddress(String depositAddress);

    /** Utilisé pour la déduplication : une même transaction on-chain ne doit être traitée qu'une fois. */
    Optional<Transaction> findByOnChainTxHash(String onChainTxHash);

    List<Transaction> findByStatus(TransactionStatus status);

    List<Transaction> findByStatusIn(Collection<TransactionStatus> statuses);

    /** Utilisé par le job planifié d'expiration des transactions non déposées à temps. */
    List<Transaction> findByStatusAndExpiresAtBefore(TransactionStatus status, Instant threshold);

    List<Transaction> findByDestinationPhoneNumberOrderByCreatedAtDesc(String destinationPhoneNumber);

    /**
     * Verrou pessimiste en écriture : indispensable pour sérialiser les transitions concurrentes
     * de statut d'une même transaction (webhook blockchain vs webhook agrégateur vs job d'expiration).
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.id = :id")
    Optional<Transaction> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.reference = :reference")
    Optional<Transaction> findByReferenceForUpdate(@Param("reference") String reference);
}
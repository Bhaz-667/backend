package com.kalos.backend.repository;

import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface TransactionRepository extends JpaRepository<Transaction, UUID>, JpaSpecificationExecutor<Transaction> {

    Optional<Transaction> findByReference(String reference);

    boolean existsByReference(String reference);

    Optional<Transaction> findByDepositAddress(String depositAddress);

    Optional<Transaction> findByOnChainTxHash(String onChainTxHash);

    Optional<Transaction> findByPayoutProviderReference(String payoutProviderReference);

    /** Permet de retrouver une transaction du Flux 2 grâce au jeton de collecte PayDunya. */
    Optional<Transaction> findByCollectToken(String collectToken);

    List<Transaction> findByStatus(TransactionStatus status);

    List<Transaction> findByStatusIn(Collection<TransactionStatus> statuses);

    List<Transaction> findByStatusAndExpiresAtBefore(TransactionStatus status, Instant threshold);

    /** Utilisé par le job de réconciliation (Étape 8) pour cibler les transactions bloquées depuis trop longtemps dans un statut donné. */
    List<Transaction> findByStatusAndUpdatedAtBefore(TransactionStatus status, Instant threshold);

    List<Transaction> findByDestinationPhoneNumberOrderByCreatedAtDesc(String destinationPhoneNumber);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.id = :id")
    Optional<Transaction> findByIdForUpdate(@Param("id") UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.reference = :reference")
    Optional<Transaction> findByReferenceForUpdate(@Param("reference") String reference);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from Transaction t where t.depositAddress = :depositAddress")
    Optional<Transaction> findByDepositAddressForUpdate(@Param("depositAddress") String depositAddress);

    boolean existsByPayoutProviderReferenceAndIdNot(String payoutProviderReference, UUID id);

    boolean existsByOnChainTxHashAndIdNot(String onChainTxHash, UUID id);

    boolean existsByRefundProofReferenceAndIdNot(String refundProofReference, UUID id);
}
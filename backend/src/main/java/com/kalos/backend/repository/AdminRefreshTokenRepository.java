package com.kalos.backend.repository;

import com.kalos.backend.entity.AdminRefreshToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface AdminRefreshTokenRepository extends JpaRepository<AdminRefreshToken, UUID> {

    Optional<AdminRefreshToken> findByTokenHash(String tokenHash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AdminRefreshToken t where t.tokenHash = :hash")
    Optional<AdminRefreshToken> findByTokenHashForUpdate(@Param("hash") String hash);

    @Modifying
    @Query("update AdminRefreshToken t set t.revokedAt = :now where t.familyId = :familyId and t.revokedAt is null")
    int revokeFamily(@Param("familyId") UUID familyId, @Param("now") Instant now);

    @Modifying
    @Query("update AdminRefreshToken t set t.revokedAt = :now where t.adminUserId = :adminId and t.revokedAt is null")
    int revokeAllForAdmin(@Param("adminId") UUID adminId, @Param("now") Instant now);

    @Modifying
    @Query("delete from AdminRefreshToken t where t.expiresAt < :threshold")
    int deleteExpiredBefore(@Param("threshold") Instant threshold);
}
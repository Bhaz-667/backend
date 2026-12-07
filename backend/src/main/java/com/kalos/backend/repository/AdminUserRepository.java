package com.kalos.backend.repository;

import com.kalos.backend.entity.AdminUser;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AdminUserRepository extends JpaRepository<AdminUser, UUID> {

    Optional<AdminUser> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    long count();

    // Verrous écrits en @Query (et non via findById) : la collection EAGER "roles" ferait sinon une jointure
    // externe, et PostgreSQL refuse FOR UPDATE sur le côté nullable d'une jointure externe.

    /** @param email déjà normalisé en minuscules. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AdminUser u where lower(u.email) = :email")
    Optional<AdminUser> findByEmailForUpdate(@Param("email") String email);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from AdminUser u where u.id = :id")
    Optional<AdminUser> findByIdForUpdate(@Param("id") UUID id);

    /**
     * Verrouille, dans l'ordre des identifiants (pas d'interblocage), tous les SUPER_ADMIN actifs. Sert au garde-fou
     * "dernier SUPER_ADMIN" (F2b) : deux démissions simultanées ne peuvent pas vider le rôle.
     */
    @Query(value = """
        SELECT u.* FROM admin_users u
        WHERE u.status = 'ACTIVE'
          AND EXISTS (SELECT 1 FROM admin_roles r WHERE r.admin_user_id = u.id AND r.role = 'SUPER_ADMIN')
        ORDER BY u.id
        FOR UPDATE
        """, nativeQuery = true)
    List<AdminUser> lockActiveSuperAdmins();
}
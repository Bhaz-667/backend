package com.kalos.backend.repository;

import com.kalos.backend.entity.SystemConfig;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SystemConfigRepository extends JpaRepository<SystemConfig, UUID> {

    Optional<SystemConfig> findByConfigKey(String configKey);

    boolean existsByConfigKey(String configKey);

    List<SystemConfig> findByIsEditableTrue();

    List<SystemConfig> findByConfigKeyIn(Collection<String> keys);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from SystemConfig c where c.configKey in :keys order by c.configKey")
    List<SystemConfig> lockByConfigKeyIn(@Param("keys") Collection<String> keys);
}
package com.kalos.backend.repository;

import com.kalos.backend.entity.SystemConfigChange;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;

import java.util.UUID;

public interface SystemConfigChangeRepository extends Repository<SystemConfigChange, UUID> {

    SystemConfigChange save(SystemConfigChange change);

    Page<SystemConfigChange> findByConfigKeyOrderByChangedAtDesc(String configKey, Pageable pageable);

    Page<SystemConfigChange> findAllByOrderByChangedAtDesc(Pageable pageable);
}
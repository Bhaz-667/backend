package com.kalos.backend.repository;

import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.enums.CryptoNetworkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CryptoNetworkRepository extends JpaRepository<CryptoNetwork, UUID> {

    Optional<CryptoNetwork> findByNetworkCode(CryptoNetworkCode networkCode);

    List<CryptoNetwork> findByIsActiveTrue();

    boolean existsByNetworkCodeAndIsActiveTrue(CryptoNetworkCode networkCode);
}
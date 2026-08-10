package com.kalos.backend.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.kalos.backend.entity.ExchangeRate;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ExchangeRateRepository extends JpaRepository<ExchangeRate, UUID> {

    /** Taux actuellement en vigueur pour une paire de devises donnée (ex: USDT -> XOF). */
    Optional<ExchangeRate> findFirstByBaseCurrencyAndQuoteCurrencyAndIsActiveTrueOrderByEffectiveFromDesc(
            String baseCurrency, String quoteCurrency
    );

    /** Historique complet, paginé, pour audit et reporting. */
    List<ExchangeRate> findByBaseCurrencyAndQuoteCurrencyOrderByEffectiveFromDesc(
            String baseCurrency, String quoteCurrency, Pageable pageable
    );

    /**
     * Désactive tout taux actif existant pour une paire donnée avant l'insertion d'un nouveau taux,
     * garantissant qu'un seul taux "is_active = true" existe à tout instant par paire.
     */
    @Modifying
    @Query("""
        update ExchangeRate e
        set e.isActive = false, e.effectiveTo = :effectiveTo
        where e.baseCurrency = :baseCurrency
          and e.quoteCurrency = :quoteCurrency
          and e.isActive = true
        """)
    int deactivateCurrentActiveRate(
            @Param("baseCurrency") String baseCurrency,
            @Param("quoteCurrency") String quoteCurrency,
            @Param("effectiveTo") Instant effectiveTo
    );
}
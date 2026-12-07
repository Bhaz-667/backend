package com.kalos.backend.config;

import com.kalos.backend.service.AdminBootstrapService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;

/** S'exécute après Flyway et l'initialisation du contexte. */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrapRunner implements ApplicationRunner {

    private final AdminBootstrapService bootstrapService;

    @Override
    public void run(ApplicationArguments args) {
        try {
            bootstrapService.bootstrapIfNeeded();
        } catch (DataIntegrityViolationException e) {
            // Démarrage simultané de deux instances : l'autre a créé le compte (index unique sur l'e-mail).
            log.info("Bootstrap admin déjà effectué par une autre instance");
        }
    }
}
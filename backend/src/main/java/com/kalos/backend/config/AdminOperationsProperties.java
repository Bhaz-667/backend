package com.kalos.backend.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
@ConfigurationProperties(prefix = "kalos.admin.operations")
@Getter
@Setter
public class AdminOperationsProperties {
    /** Au-delà, une transaction en cours de versement est signalée MANUAL_REVIEW. */
    private Duration stuckProcessingThreshold = Duration.ofMinutes(30);
}
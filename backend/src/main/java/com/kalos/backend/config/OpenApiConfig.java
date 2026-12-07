package com.kalos.backend.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration SpringDoc / Swagger UI (accessible par défaut sur /swagger-ui.html).
 * Nécessite la dépendance pom.xml : org.springdoc:springdoc-openapi-starter-webmvc-ui.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI kalosOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("KALOS Backend API")
                        .description("API de transfert Crypto (USDT-TRC20 / USDT-BEP20) vers Mobile Money, "
                                + "sans création de compte (account-less). Flux : quote -> initiation -> dépôt on-chain "
                                + "-> versement Mobile Money.")
                        .version("v1")
                        .contact(new Contact().name("Équipe KALOS"))
                        .license(new License().name("Propriétaire - Tous droits réservés")))
                .components(new Components()
                        .addSecuritySchemes("IdempotencyKey", new SecurityScheme()
                                .type(SecurityScheme.Type.APIKEY)
                                .in(SecurityScheme.In.HEADER)
                                .name("Idempotency-Key")
                                .description("Clé unique générée côté client mobile pour chaque tentative d'initiation "
                                        + "de transaction, garantissant qu'un double envoi réseau ne crée jamais deux transactions.")));
    }
}
package com.pilote.commun.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuration springdoc-openapi : titre de l'API et schéma Bearer JWT
 * utilisable directement depuis Swagger UI (bouton "Authorize").
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI piloteOpenAPI() {
        // Nom logique du schéma de sécurité réutilisé dans le SecurityRequirement.
        final String schemaSecurite = "bearerAuth";
        return new OpenAPI()
                .info(new Info()
                        .title("PILOTE API")
                        .description("API REST de pilotage de projets — NUMERIA SARL")
                        .version("v1"))
                // Déclare le schéma HTTP Bearer (JWT) dans les composants OpenAPI.
                .components(new Components().addSecuritySchemes(schemaSecurite,
                        new SecurityScheme()
                                .name(schemaSecurite)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                // Applique ce schéma globalement à toutes les opérations documentées.
                .addSecurityItem(new SecurityRequirement().addList(schemaSecurite));
    }
}

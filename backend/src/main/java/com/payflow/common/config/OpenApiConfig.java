package com.payflow.common.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI / Swagger UI metadata. A bearer-JWT security scheme is pre-registered
 * so that once authentication lands (Phase 2) protected endpoints document it.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI paysphereOpenAPI() {
        final String schemeName = "bearer-jwt";
        return new OpenAPI()
                .info(new Info()
                        .title("PaySphere AI API")
                        .description("AI-Powered B2B Commerce & Procurement Platform")
                        .version("v1")
                        .license(new License().name("MIT")))
                .components(new Components().addSecuritySchemes(schemeName,
                        new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")));
    }
}

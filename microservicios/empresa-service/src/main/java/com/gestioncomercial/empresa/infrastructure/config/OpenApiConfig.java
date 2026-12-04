package com.gestioncomercial.empresa.infrastructure.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

// lo que aparece en Swagger para empresa-service (igual que el OpenApiConfig del monolito)
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearerAuth";

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI()
                .info(new Info()
                        .title("empresa-service")
                        .version("1.0")
                        .description("Microservicio de empresas: alta, consulta, búsqueda paginada, "
                                + "actualización y borrado"))

                // "Try it out" envía las peticiones a la MISMA dirección desde la que se abrió
                // Swagger (el gateway, 8000), y no a empresa-service:8081, que en Docker está
                // cerrado
                .servers(List.of(new Server().url("/").description("API Gateway")))

                // botón "Authorize": el token JWT del login del monolito sirve también aquí
                .components(new Components()
                        .addSecuritySchemes(ESQUEMA, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA));
    }
}
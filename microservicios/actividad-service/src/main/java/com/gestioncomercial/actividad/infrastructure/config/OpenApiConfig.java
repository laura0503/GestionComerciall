package com.gestioncomercial.actividad.infrastructure.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;

// lo que aparece en Swagger para actividad-service (igual que el OpenApiConfig del monolito)
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA = "bearerAuth";

    @Bean
    public OpenAPI apiInfo() {
        return new OpenAPI()
                .info(new Info()
                        .title("actividad-service")
                        .version("1.0")
                        .description("Microservicio de actividades: llamadas, reuniones, correos y tareas "
                                + "de cada empresa"))

                // "Try it out" envía las peticiones a la MISMA dirección desde la que se abrió
                // Swagger (el gateway, 8000), y no a actividad-service:8082, que en Docker está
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
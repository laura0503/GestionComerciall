package com.gestioncomercial.gestion_comercial.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con el microservicio de empresas.
// Está en config/ (y no en contacto/) porque lo usan contacto, oportunidad y actividad
@Configuration
public class EmpresaServiceClientConfig {

    @Bean
    public RestClient empresaServiceClient(@Value("${empresa-service.url}") String url) {
        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8081
                // "reenviar el token" (token relay): empresa-service pide token, así que cada llamada
                // lleva el MISMO token de la persona que hizo la petición al monolito
                .requestInterceptor((peticion, cuerpo, ejecucion) -> {
                    Authentication usuario = SecurityContextHolder.getContext().getAuthentication();
                    if (usuario instanceof JwtAuthenticationToken jwt) {
                        peticion.getHeaders().setBearerAuth(jwt.getToken().getTokenValue());
                    }
                    return ejecucion.execute(peticion, cuerpo);
                })
                .build();
    }
}

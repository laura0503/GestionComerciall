package com.gestioncomercial.actividad.infrastructure.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con el microservicio de empresas.
// lo usa EmpresaConsultaHttpAdapter para preguntar si una empresa existe
@Configuration
public class EmpresaServiceClientConfig {

    @Bean
    public RestClient empresaServiceClient(@Value("${empresa-service.url}") String url,
            @Value("${http-client.connect-timeout}") Duration connectTimeout,
            @Value("${http-client.read-timeout}") Duration readTimeout) {

        // la "fábrica" que crea las conexiones HTTP, con sus tiempos máximos de espera
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(connectTimeout); // máximo para CONECTAR
        fabrica.setReadTimeout(readTimeout); // máximo para que CONTESTE

        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8081
                .requestFactory(fabrica) // usa la fábrica con timeouts
                // "reenviar el token" (token relay): empresa-service pide token, así que cada llamada
                // lleva el MISMO token de la persona que hizo la petición a actividad-service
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

package com.gestioncomercial.gestion_comercial.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con el microservicio de empresas.
// Está en config/ (y no en contacto/) porque luego lo usarán también oportunidad y actividad
@Configuration
public class EmpresaServiceClientConfig {

    @Bean
    public RestClient empresaServiceClient(@Value("${empresa-service.url}") String url) {
        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8081
                .build();
    }
}
package com.gestioncomercial.empresa.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con el monolito (gestion-comercial, puerto 8080).
// Es el mismo patrón que EmpresaServiceClientConfig del monolito, pero en la otra dirección
@Configuration
public class GestionComercialClientConfig {

    @Bean
    public RestClient gestionComercialClient(@Value("${gestion-comercial.url}") String url) {
        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8080
                .build();
    }
}

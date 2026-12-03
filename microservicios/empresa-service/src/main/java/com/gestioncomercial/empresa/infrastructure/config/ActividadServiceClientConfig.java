package com.gestioncomercial.empresa.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con actividad-service (puerto 8082).
// Igual que GestionComercialClientConfig, pero con otra dirección.
//
// Ahora hay DOS beans de tipo RestClient: por eso quien los usa tiene que decir
// CUÁL quiere con @Qualifier("actividadServiceClient") o @Qualifier("gestionComercialClient")
@Configuration
public class ActividadServiceClientConfig {

    @Bean
    public RestClient actividadServiceClient(@Value("${actividad-service.url}") String url) {
        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8082
                .build();
    }
}

package com.gestioncomercial.empresa.infrastructure.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con cita-service (puerto 8082).
// Igual que GestionComercialClientConfig, pero con otra dirección.
//
// Ahora hay DOS beans de tipo RestClient: por eso quien los usa tiene que decir
// CUÁL quiere con @Qualifier("citaServiceClient") o @Qualifier("gestionComercialClient")
@Configuration
public class CitaServiceClientConfig {

    @Bean
    public RestClient citaServiceClient(@Value("${cita-service.url}") String url,
            @Value("${http-client.connect-timeout}") Duration connectTimeout,
            @Value("${http-client.read-timeout}") Duration readTimeout) {

        // la "fábrica" que crea las conexiones HTTP, con sus tiempos máximos de espera
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(connectTimeout); // máximo para CONECTAR
        fabrica.setReadTimeout(readTimeout); // máximo para que CONTESTE

        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8082
                .requestFactory(fabrica) // usa la fábrica con timeouts
                .build();
    }
}

package com.gestioncomercial.empresa.infrastructure.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

// crea el cliente HTTP para hablar con el monolito (gestion-comercial, puerto 8080).
// Es el mismo patrón que EmpresaServiceClientConfig del monolito, pero en la otra dirección
@Configuration
public class GestionComercialClientConfig {

    @Bean
    public RestClient gestionComercialClient(@Value("${gestion-comercial.url}") String url,
            @Value("${http-client.connect-timeout}") Duration connectTimeout,
            @Value("${http-client.read-timeout}") Duration readTimeout) {

        // la "fábrica" que crea las conexiones HTTP, con sus tiempos máximos de espera
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(connectTimeout); // máximo para CONECTAR
        fabrica.setReadTimeout(readTimeout); // máximo para que CONTESTE

        return RestClient.builder()
                .baseUrl(url) // todas las peticiones empezarán por http://localhost:8080
                .requestFactory(fabrica) // usa la fábrica con timeouts
                .build();
    }
}

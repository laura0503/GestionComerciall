package com.gestioncomercial.gestion_comercial.espacio.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gestioncomercial.gestion_comercial.espacio.application.port.out.EspacioRepositoryPort;
import com.gestioncomercial.gestion_comercial.espacio.application.port.out.ProyectoDeEspacioPort;
import com.gestioncomercial.gestion_comercial.espacio.application.service.EspacioService;

// enchufa el núcleo de Espacio con sus adaptadores
@Configuration
public class EspacioConfig {

    @Bean
    public EspacioService espacioService(EspacioRepositoryPort espacioRepository,
            ProyectoDeEspacioPort proyectos) {
        return new EspacioService(espacioRepository, proyectos);
    }
}
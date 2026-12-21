package com.gestioncomercial.cita.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gestioncomercial.cita.application.port.out.CitaRepositoryPort;
import com.gestioncomercial.cita.application.port.out.ClienteConsultaPort;
import com.gestioncomercial.cita.application.service.CitaService;

// aquí se "enchufa" todo: Spring crea el service pasándole los adaptadores
@Configuration
public class CitaConfig {

    @Bean
    public CitaService citaService(CitaRepositoryPort citaRepository,
            ClienteConsultaPort clienteConsulta) {
        return new CitaService(citaRepository, clienteConsulta);
    }
}

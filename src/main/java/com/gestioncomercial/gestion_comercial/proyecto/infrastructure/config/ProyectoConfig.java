package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ContactoDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ClienteDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.ProyectoRepositoryPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.service.ProyectoService;

// enchufa el núcleo de Proyecto con sus adaptadores
@Configuration
public class ProyectoConfig {

    @Bean
    public ProyectoService proyectoService(ProyectoRepositoryPort proyectoRepository,
            ClienteDeProyectoPort clientes, ContactoDeProyectoPort contactos, EspacioDeProyectoPort espacios) {
        return new ProyectoService(proyectoRepository, clientes, contactos, espacios);
    }
}

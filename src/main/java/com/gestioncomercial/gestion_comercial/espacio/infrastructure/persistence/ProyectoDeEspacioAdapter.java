package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.espacio.application.port.out.ProyectoDeEspacioPort;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoJpaRepository;

// responde "¿existe el proyecto?" mirando la tabla proyecto (está en la misma BD).
// Solo la infraestructura toca a proyecto; el núcleo de espacio no lo conoce
@Component
public class ProyectoDeEspacioAdapter implements ProyectoDeEspacioPort {

    private final ProyectoJpaRepository proyectoJpaRepository;

    public ProyectoDeEspacioAdapter(ProyectoJpaRepository proyectoJpaRepository) {
        this.proyectoJpaRepository = proyectoJpaRepository;
    }

    @Override
    public boolean existe(Long proyectoId) {
        return proyectoJpaRepository.existsById(proyectoId);
    }
}

package com.gestioncomercial.gestion_comercial.contacto.infrastructure.persistence;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.contacto.application.port.out.ProyectosDeContactoPort;
import com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence.ProyectoJpaRepository;

// responde "¿aparece este contacto en algun proyecto?"
@Component
public class ProyectosDeContactoAdapter implements ProyectosDeContactoPort {

    private final ProyectoJpaRepository proyectoRepository;

    public ProyectosDeContactoAdapter(ProyectoJpaRepository proyectoRepository) {
        this.proyectoRepository = proyectoRepository;
    }

    @Override
    public boolean tieneProyectos(Long contactoId) {
        return proyectoRepository.existsByContactoId(contactoId);
    }
}

package com.gestioncomercial.gestion_comercial.proyecto.infrastructure.persistence;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

import com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence.EspacioEntity;
import com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence.EspacioJpaRepository;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioDeProyectoPort;
import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioPrincipal;

// responde "¿cuál es el primer espacio de cada uno de estos proyectos?" mirando la tabla espacio
@Component
public class EspacioDeProyectoAdapter implements EspacioDeProyectoPort {

    private final EspacioJpaRepository espacioJpaRepository;

    public EspacioDeProyectoAdapter(EspacioJpaRepository espacioJpaRepository) {
        this.espacioJpaRepository = espacioJpaRepository;
    }

    @Override
    public Map<Long, EspacioPrincipal> primeros(List<Long> proyectoIds) {
        if (proyectoIds.isEmpty()) {
            return Map.of(); // sin proyectos no hace falta ir a la BD
        }
        return espacioJpaRepository.buscarPrimeros(proyectoIds).stream()
                .collect(Collectors.toMap(EspacioEntity::getProyectoId, EspacioDeProyectoAdapter::aPrincipal));
    }

    private static EspacioPrincipal aPrincipal(EspacioEntity e) {
        return new EspacioPrincipal(e.getTipo().name(), e.getPared(), e.getSuelo(), e.getMuebles(),
                e.getDetalles());
    }
}

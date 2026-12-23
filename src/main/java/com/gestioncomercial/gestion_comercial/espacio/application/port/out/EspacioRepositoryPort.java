package com.gestioncomercial.gestion_comercial.espacio.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// lo que el núcleo necesita para guardar/leer espacios
public interface EspacioRepositoryPort {
    Espacio guardar(Espacio espacio);

    Optional<Espacio> buscarPorId(Long id);

    // en el orden en que se crearon
    List<Espacio> buscarPorProyecto(Long proyectoId);

    void borrar(Long id);
}

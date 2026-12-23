package com.gestioncomercial.gestion_comercial.espacio.infrastructure.web.dto;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.TipoEspacio;

// lo que se devuelve: los colores sueltos, como en el request
public record EspacioResponse(Long id, Long proyectoId, TipoEspacio tipo, String nombre,
        String pared, String suelo, String muebles, String detalles) {

    public static EspacioResponse desde(Espacio e) {
        return new EspacioResponse(e.getId(), e.getProyectoId(), e.getTipo(), e.getNombre(),
                e.getColores().pared(), e.getColores().suelo(), e.getColores().muebles(),
                e.getColores().detalles());
    }
}

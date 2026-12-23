package com.gestioncomercial.gestion_comercial.espacio.infrastructure.persistence;

import com.gestioncomercial.gestion_comercial.espacio.domain.model.Colores;
import com.gestioncomercial.gestion_comercial.espacio.domain.model.Espacio;

// traductor entre el dominio (Colores juntos) y la tabla (4 columnas)
public class EspacioMapper {

    private EspacioMapper() {
    }

    public static EspacioEntity aEntity(Espacio e) {
        Colores c = e.getColores();
        return new EspacioEntity(e.getId(), e.getProyectoId(), e.getTipo(), e.getNombre(),
                c.pared(), c.suelo(), c.muebles(), c.detalles());
    }

    public static Espacio aDominio(EspacioEntity e) {
        return new Espacio(e.getId(), e.getProyectoId(), e.getTipo(), e.getNombre(),
                new Colores(e.getPared(), e.getSuelo(), e.getMuebles(), e.getDetalles()));
    }
}

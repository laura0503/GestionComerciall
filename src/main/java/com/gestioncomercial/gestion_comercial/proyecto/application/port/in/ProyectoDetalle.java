package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

import com.gestioncomercial.gestion_comercial.proyecto.application.port.out.EspacioPrincipal;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// lo que devuelven los casos de uso: el proyecto + los nombres que enseña la API
// + su primer espacio (null si aún no tiene), para dibujar el pósit
public record ProyectoDetalle(Proyecto proyecto, String clienteNombre, String contactoNombre,
        EspacioPrincipal espacio) {
}

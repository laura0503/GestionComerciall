package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

import java.util.List;
import java.util.Map;

import com.gestioncomercial.gestion_comercial.proyecto.domain.model.EspacioPrincipal;

// el primer espacio de VARIOS proyectos de una vez (una sola consulta para toda la página).
// Los proyectos sin espacios no aparecen en el mapa
public interface EspacioDeProyectoPort {
    Map<Long, EspacioPrincipal> primeros(List<Long> proyectoIds);
}

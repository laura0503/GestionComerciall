package com.gestioncomercial.actividad.application.port.out;

import java.util.List;
import java.util.Optional; // "puede que haya algo o puede que no"

import com.gestioncomercial.actividad.domain.model.Actividad;

// "necesito alguien que me guarde y me lea actividades"
// es como tu ActividadRepository de siempre, pero SIN extender JpaRepository
// → el núcleo no sabe que existe JPA
public interface ActividadRepositoryPort {

    Actividad guardar(Actividad actividad); // guarda y devuelve con id

    Optional<Actividad> buscarPorId(Long id); // puede no existir → Optional

    List<Actividad> buscarPorEmpresa(Long empresaId);

    List<Actividad> buscarPendientes(); // completada = false

    void borrar(Long id);
}

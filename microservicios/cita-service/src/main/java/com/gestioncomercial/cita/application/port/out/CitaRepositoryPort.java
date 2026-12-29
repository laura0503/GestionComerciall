package com.gestioncomercial.cita.application.port.out;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional; // "puede que haya algo o puede que no"

import com.gestioncomercial.cita.domain.model.Cita;

// "necesito alguien que me guarde y me lea citas"
// es como tu CitaRepository de siempre, pero SIN extender JpaRepository
// → el núcleo no sabe que existe JPA
public interface CitaRepositoryPort {

    Cita guardar(Cita cita); // guarda y devuelve con id

    Optional<Cita> buscarPorId(Long id); // puede no existir → Optional

    List<Cita> buscarPorCliente(Long clienteId);

    List<Cita> buscarPendientes(); // completada = false
    List<Cita> buscarEntre(LocalDateTime inicio, LocalDateTime fin); // fin no incluido

    boolean existeDeCliente(Long clienteId); // ¿tiene alguno ese cliente?

    void borrar(Long id);
}

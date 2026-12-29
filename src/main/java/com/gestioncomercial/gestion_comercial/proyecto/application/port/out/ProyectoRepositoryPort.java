package com.gestioncomercial.gestion_comercial.proyecto.application.port.out;

import java.util.List;
import java.util.Optional;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Proyecto;

// lo que el núcleo necesita para guardar/leer proyectos
public interface ProyectoRepositoryPort {
    Proyecto guardar(Proyecto proyecto);

    Optional<Proyecto> buscarPorId(Long id);

    // una PÁGINA de proyectos (no todos): página 0 = la primera
    Pagina<Proyecto> buscarTodos(int pagina, int tamano, String ordenarPor);

    Pagina<Proyecto> buscarPorFase(Fase fase, int pagina, int tamano, String ordenarPor);

    List<Proyecto> buscarPorCliente(Long clienteId);

    boolean existeDeCliente(Long clienteId); // ¿tiene alguno ese cliente?

    void borrar(Long id);
}

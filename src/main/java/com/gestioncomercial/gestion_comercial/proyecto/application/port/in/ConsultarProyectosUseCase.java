package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

import java.util.List;

import com.gestioncomercial.gestion_comercial.compartido.Pagina;
import com.gestioncomercial.gestion_comercial.proyecto.domain.model.Fase;

// caso de uso: leer proyectos (no modifica nada)
public interface ConsultarProyectosUseCase {
    // una página de proyectos; fase null → de todas las fases
    Pagina<ProyectoDetalle> listar(Fase fase, int pagina, int tamano, String ordenarPor);

    ProyectoDetalle buscarPorId(Long id);

    List<ProyectoDetalle> listarPorCliente(Long clienteId);

    boolean tieneProyectos(Long clienteId); // lo pregunta cliente-service antes de borrar un cliente
}

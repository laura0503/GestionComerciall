package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

// caso de uso: cambiar todos los datos de un proyecto
public interface ActualizarProyectoUseCase {
    ProyectoDetalle actualizar(Long id, DatosProyecto datos);
}

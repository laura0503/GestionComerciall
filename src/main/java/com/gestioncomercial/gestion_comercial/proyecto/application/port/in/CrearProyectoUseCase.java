package com.gestioncomercial.gestion_comercial.proyecto.application.port.in;

// caso de uso: dar de alta un proyecto
public interface CrearProyectoUseCase {
    ProyectoDetalle crear(DatosProyecto datos);
}

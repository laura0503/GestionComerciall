package com.gestioncomercial.gestion_comercial.proyecto.domain.exception;

// error de negocio: el proyecto no existe → 404
public class ProyectoNoEncontradoException extends RuntimeException {

    public ProyectoNoEncontradoException(Long id) {
        super("Proyecto no encontrado con id " + id);
    }
}

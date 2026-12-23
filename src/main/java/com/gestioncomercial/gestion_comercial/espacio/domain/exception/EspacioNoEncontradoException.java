package com.gestioncomercial.gestion_comercial.espacio.domain.exception;

// error de negocio: el espacio no existe (o no es de ese proyecto) → 404
public class EspacioNoEncontradoException extends RuntimeException {

    public EspacioNoEncontradoException(Long id) {
        super("Espacio no encontrado con id " + id);
    }
}
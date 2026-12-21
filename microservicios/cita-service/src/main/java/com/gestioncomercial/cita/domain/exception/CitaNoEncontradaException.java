package com.gestioncomercial.cita.domain.exception;

public class CitaNoEncontradaException extends RuntimeException {
    public CitaNoEncontradaException(Long id) {
        super("Cita no encontrada con id " + id);
    }

}

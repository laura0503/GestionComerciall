package com.gestioncomercial.cita.domain.exception;

// error de negocio: no se puede completar dos veces → 409
public class CitaYaCompletadaException extends RuntimeException {
    public CitaYaCompletadaException(Long id) {
        super("La cita " + id + " ya está completada");
    }
}

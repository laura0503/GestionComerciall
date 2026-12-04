package com.gestioncomercial.empresa.domain.exception;

// regla de NEGOCIO: no se puede borrar una empresa con datos relacionados → 409.
// Está en domain/ (no en infrastructure/): el núcleo no puede depender de lo de fuera
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
